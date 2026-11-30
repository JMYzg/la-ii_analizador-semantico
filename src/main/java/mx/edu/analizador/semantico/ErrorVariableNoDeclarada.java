package mx.edu.analizador.semantico;

import mx.edu.analizador.lexico.TipoToken;
import mx.edu.analizador.lexico.Token;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class ErrorVariableNoDeclarada {

    private static final String NOMBRE = "Variable no declarada";

    private static final Set<String> TIPOS = Set.of(
            "int", "char", "float", "double", "long", "short",
            "signed", "unsigned", "void", "_Bool", "_Complex");

    private static final Set<String> MODIFICADORES = Set.of(
            "const", "static", "extern", "register", "volatile", "auto", "inline", "restrict");

    private static final Set<String> PREDEFINIDOS = Set.of(
            "NULL", "EOF", "stdin", "stdout", "stderr", "true", "false",
            "EXIT_SUCCESS", "EXIT_FAILURE", "INT_MAX", "INT_MIN", "RAND_MAX", "BUFSIZ");

    private static final Pattern DEFINE = Pattern.compile("#\\s*define\\s+([A-Za-z_][A-Za-z0-9_]*)");


    private static class Declaracion {
        final int profundidad;
        boolean esperaDeclarador = true;

        Declaracion(int profundidad) {
            this.profundidad = profundidad;
        }
    }

    public List<ErrorSemantico> analizar(List<Token> tokens) {
        List<ErrorSemantico> errores = new ArrayList<>();

        Set<String> declaradas = new HashSet<>(PREDEFINIDOS);
        Set<String> tiposPropios = new HashSet<>();
        Deque<Declaracion> declaraciones = new ArrayDeque<>();
        int profundidad = 0;
        boolean enTypedef = false;

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            Token anterior = i > 0 ? tokens.get(i - 1) : null;
            Token siguiente = i + 1 < tokens.size() ? tokens.get(i + 1) : null;
            Declaracion actual = declaraciones.peek();

            switch (token.tipo()) {

                case DIRECTIVA -> {
                    Matcher m = DEFINE.matcher(token.lexema());
                    if (m.find()) declaradas.add(m.group(1));
                }

                case PALABRA_RESERVADA -> {
                    String palabra = token.lexema();
                    if (palabra.equals("typedef")) {
                        enTypedef = true;
                    } else if (TIPOS.contains(palabra) || MODIFICADORES.contains(palabra)) {
                        iniciarDeclaracion(declaraciones, profundidad);
                    } else if (palabra.equals("struct") || palabra.equals("union") || palabra.equals("enum")) {
                        iniciarDeclaracion(declaraciones, profundidad);
                        // se salta "struct Nombre { ... }" completo; el índice queda en la última pieza
                        i = saltarEstructura(tokens, i, palabra.equals("enum"), declaradas);
                    } else if (palabra.equals("goto") && siguiente != null) {
                        i++;   // la etiqueta de goto no es una variable
                    }
                }

                case SIMBOLO -> {
                    switch (token.lexema()) {
                        case "(" -> {
                            if (actual != null && actual.profundidad == profundidad && actual.esperaDeclarador
                                    && esOperador(siguiente, "*")) {
                                declararPunteroAFuncion(tokens, i, declaradas);
                            }
                            profundidad++;
                        }
                        case "[" -> profundidad++;
                        case "{" -> {
                            if (esSimbolo(anterior, ")")) {
                                cerrarDeclaraciones(declaraciones, profundidad, true);
                            }
                            profundidad++;
                        }
                        case ")", "]", "}" -> {
                            profundidad = Math.max(0, profundidad - 1);
                            cerrarDeclaraciones(declaraciones, profundidad, false);
                        }
                        case ";" -> {
                            cerrarDeclaraciones(declaraciones, profundidad, true);
                            enTypedef = false;
                        }
                        case "," -> {
                            if (actual != null && actual.profundidad == profundidad) {
                                actual.esperaDeclarador = true;   // int a, b;
                            }
                        }
                        default -> { }
                    }
                }

                case OPERADOR -> {
                    if (token.lexema().equals("=") && actual != null && actual.profundidad == profundidad) {
                        actual.esperaDeclarador = false;
                    }
                }

                case IDENTIFICADOR -> {
                    String nombre = token.lexema();

                    if (esOperador(anterior, ".") || esOperador(anterior, "->")) continue;

                    if (tiposPropios.contains(nombre) && esUsoComoTipo(anterior, siguiente)) {
                        iniciarDeclaracion(declaraciones, profundidad);
                        continue;
                    }

                    if (actual != null && actual.profundidad == profundidad && actual.esperaDeclarador) {
                        declaradas.add(nombre);
                        if (enTypedef) tiposPropios.add(nombre);
                        actual.esperaDeclarador = false;
                        continue;
                    }

                    boolean inicioDeSentencia = anterior == null || esSimbolo(anterior, ";")
                            || esSimbolo(anterior, "{") || esSimbolo(anterior, "}");
                    if (inicioDeSentencia && esOperador(siguiente, ":")) continue;

                    if (esSimbolo(siguiente, "(")) continue;

                    if (!declaradas.contains(nombre)) {
                        errores.add(crearError(token));
                    }
                }

                default -> { }
            }
        }
        return errores;
    }


    private void iniciarDeclaracion(Deque<Declaracion> declaraciones, int profundidad) {
        Declaracion actual = declaraciones.peek();
        if (actual != null && actual.profundidad == profundidad) {
            actual.esperaDeclarador = true;
        } else {
            declaraciones.push(new Declaracion(profundidad));
        }
    }

    private void cerrarDeclaraciones(Deque<Declaracion> declaraciones, int profundidad, boolean incluirNivelActual) {
        while (!declaraciones.isEmpty()) {
            int nivel = declaraciones.peek().profundidad;
            if (nivel > profundidad || (incluirNivelActual && nivel == profundidad)) {
                declaraciones.pop();
            } else {
                break;
            }
        }
    }

    private int saltarEstructura(List<Token> tokens, int indice, boolean esEnum, Set<String> declaradas) {
        int j = indice + 1;
        if (j < tokens.size() && tokens.get(j).tipo() == TipoToken.IDENTIFICADOR) j++;   // etiqueta: struct Punto
        if (j >= tokens.size() || !esSimbolo(tokens.get(j), "{")) return j - 1;          // solo "struct Punto"

        int nivel = 0;
        for (int k = j; k < tokens.size(); k++) {
            Token t = tokens.get(k);
            if (esSimbolo(t, "{")) nivel++;
            if (esSimbolo(t, "}")) nivel--;
            if (nivel == 0) return k;
            if (esEnum && nivel == 1 && t.tipo() == TipoToken.IDENTIFICADOR
                    && (esSimbolo(tokens.get(k - 1), "{") || esSimbolo(tokens.get(k - 1), ","))) {
                declaradas.add(t.lexema());
            }
        }
        return tokens.size() - 1;   // llave sin cerrar
    }

    private void declararPunteroAFuncion(List<Token> tokens, int indiceParentesis, Set<String> declaradas) {
        int j = indiceParentesis + 1;
        while (j < tokens.size() && (esOperador(tokens.get(j), "*")
                || tokens.get(j).tipo() == TipoToken.PALABRA_RESERVADA)) {
            j++;
        }
        if (j < tokens.size() && tokens.get(j).tipo() == TipoToken.IDENTIFICADOR) {
            declaradas.add(tokens.get(j).lexema());
        }
    }

    private boolean esUsoComoTipo(Token anterior, Token siguiente) {
        if (siguiente == null) return false;
        return siguiente.tipo() == TipoToken.IDENTIFICADOR
                || esOperador(siguiente, "*")
                || (esSimbolo(anterior, "(") && esSimbolo(siguiente, ")"));
    }


    private ErrorSemantico crearError(Token uso) {
        String descripcion = "La variable '" + uso.lexema() + "' se usa sin haber sido declarada "
                + "(no tiene tipo de dato ni identificador previo)";
        return new ErrorSemantico(NOMBRE, descripcion, uso.linea(), uso.inicio(), uso.fin());
    }

    private boolean esSimbolo(Token token, String lexema) {
        return token != null && token.tipo() == TipoToken.SIMBOLO && token.lexema().equals(lexema);
    }

    private boolean esOperador(Token token, String lexema) {
        return token != null && token.tipo() == TipoToken.OPERADOR && token.lexema().equals(lexema);
    }
}
