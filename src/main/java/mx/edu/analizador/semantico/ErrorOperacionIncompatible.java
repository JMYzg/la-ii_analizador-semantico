package mx.edu.analizador.semantico;
import mx.edu.analizador.lexico.TipoToken;
import mx.edu.analizador.lexico.Token;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadPoolExecutor;


public class ErrorOperacionIncompatible {

    private static final String NOMBRE = "Operación entre tipos incompatibles";


    private static final Set<String> SOLO_NUMEROS = Set.of("*", "/");


    private static final Set<String> SOLO_ENTEROS = Set.of("%", "&","|", "^", "<<", ">>");


    enum TipoOperando{ENTERO, REAL, CADENA, DESCONOCIDO, CARACTER}

    public List<ErrorSemantico>  analizar(List<Token> tokens){
    List<ErrorSemantico>  errores =new ArrayList<>();

    for(int i = 1; i<tokens.size() - 1 ;i++){
        Token operador = tokens.get(i);

        if (operador.tipo()!= TipoToken.OPERADOR) continue;

        Token izquierdo = tokens.get(i-1);
        Token derecho = tokens.get(i+1);
        TipoOperando tipoIzquierdo = tipoDe(izquierdo);
        TipoOperando tipoDerecho = tipoDe(derecho);

        if (tipoIzquierdo == TipoOperando.DESCONOCIDO|| tipoDerecho == TipoOperando.DESCONOCIDO) continue;

        if (Incompatible(operador.lexema(), tipoIzquierdo, tipoDerecho)) {


            errores .add(crearError(izquierdo, operador, derecho, tipoIzquierdo, tipoDerecho));

        }
        }
        return errores;
    }
TipoOperando tipoDe(Token token){
        return switch (token.tipo()){
            case CONSTANTE_ENTERA ->  TipoOperando.ENTERO;
            case CONSTANTE_REAL ->  TipoOperando.REAL;
            case CONSTANTE_CARACTER ->   TipoOperando.CARACTER;
            case CADENA ->  TipoOperando.CADENA;
            default -> TipoOperando.DESCONOCIDO;
        };

    }
    private boolean Incompatible(String operador, TipoOperando izquierdo, TipoOperando derecho){

        boolean haycadena = izquierdo == TipoOperando.CADENA|| derecho == TipoOperando.CADENA;
        boolean hayreal = izquierdo == TipoOperando.REAL  || derecho == TipoOperando.REAL;


        if (SOLO_NUMEROS.contains(operador)){

            return haycadena;


        }

        if (SOLO_ENTEROS.contains(operador)){
            return haycadena || hayreal;
        }


        if (operador.equals("+")){
            boolean dosCadenas = izquierdo == TipoOperando.CADENA && derecho == TipoOperando.CADENA;
            return dosCadenas || (haycadena && hayreal);
        }

        if (operador.equals("-")){
            boolean numeroMenosCdena = izquierdo != TipoOperando.CADENA && derecho == TipoOperando.CADENA;
            boolean cadenaMenosReal = izquierdo == TipoOperando.CADENA && derecho == TipoOperando.REAL;
            return numeroMenosCdena || cadenaMenosReal;
        }

return false;


    }
    private ErrorSemantico crearError(Token izquierdo, Token operador, Token derecho, TipoOperando tipoIzquierdo, TipoOperando tipoDerecho){
    String descripcion = "No se puede aplicar '" + operador.lexema() + "' entre " + nombreDe(tipoIzquierdo) + " y " + nombreDe(tipoDerecho) + ": " + izquierdo.lexema() + " " + operador.lexema() + " " + derecho.lexema();



        boolean sameLine = izquierdo.linea() == derecho.linea();
        int linea = sameLine ? izquierdo.linea() : operador.linea();
        int  inicio = sameLine ? izquierdo.inicio() : operador.inicio();
        int fin = sameLine ? derecho.fin(): operador.fin();


        return new ErrorSemantico(NOMBRE, descripcion, linea, inicio, fin);


    }

    private String nombreDe(TipoOperando tipo){

        return switch (tipo){
            case ENTERO -> "un entero";
            case REAL -> "un real";
            case CADENA -> "una cadena";
            case DESCONOCIDO -> "un valor desconocido";
            case CARACTER  -> "un caracter";

        };
    }


}
