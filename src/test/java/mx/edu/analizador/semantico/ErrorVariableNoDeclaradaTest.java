package mx.edu.analizador.semantico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import mx.edu.analizador.lexico.Lexer;
import org.junit.jupiter.api.Test;

class ErrorVariableNoDeclaradaTest {

    private List<ErrorSemantico> analizar(String codigo) {
        return new ErrorVariableNoDeclarada().analizar(new Lexer().analizar(codigo));
    }

    private void assertError(ErrorSemantico error, int linea, int inicio, int fin) {
        assertEquals("Variable no declarada", error.getNombre());
        assertEquals(linea, error.getLinea());
        assertEquals(inicio, error.getInicio());
        assertEquals(fin, error.getFin());
    }

    @Test
    void asignacionSinDeclararEsError() {
        List<ErrorSemantico> errores = analizar("x = 10;");
        assertEquals(1, errores.size());
        assertError(errores.get(0), 1, 1, 1);
        assertTrue(errores.get(0).getDescripcion().contains("'x'"));
    }

    @Test
    void usoEnExpresionSinDeclararEsError() {
        List<ErrorSemantico> errores = analizar("int a = b + 1;");
        assertEquals(1, errores.size());
        assertError(errores.get(0), 1, 9, 9);
    }

    @Test
    void usoComoArgumentoSinDeclararEsError() {
        assertEquals(1, analizar("int main(void) { printf(\"%d\", y); }").size());
    }

    @Test
    void declararDespuesDeUsarSigueSiendoError() {
        List<ErrorSemantico> errores = analizar("x = 10;\nint x;\nx = 5;");
        assertEquals(1, errores.size());
        assertError(errores.get(0), 1, 1, 1);
    }

    @Test
    void variableDeclaradaNoDaError() {
        assertEquals(0, analizar("int x;\nx = 10;").size());
        assertEquals(0, analizar("int a = 5;\nint b = a + 1;").size());
    }

    @Test
    void variasDeclaracionesEnUnaLinea() {
        assertEquals(0, analizar("int a, b = 2, *c, d[3];\na = b; c = &a; d[0] = 1;").size());
    }

    @Test
    void parametrosYVariableDeFor() {
        assertEquals(0, analizar("int f(int a, char *b) { return a; }").size());
        assertEquals(0, analizar("void g() { for (int i = 0; i < 3; i++) { i = i; } }").size());
    }

    @Test
    void llamadasMiembrosYEtiquetasNoSeCuentan() {
        assertEquals(0, analizar("void h() { foo(1); }").size());           // función: error 6, no este
        assertEquals(0, analizar("struct P { int x; }; struct P p; p.x = 1;").size());
        assertEquals(0, analizar("void h() { goto fin; fin: ; }").size());
    }

    @Test
    void defineYEnumDeclaranNombres() {
        assertEquals(0, analizar("#define MAX 5\nint a[MAX];").size());
        assertEquals(0, analizar("enum Color { ROJO, VERDE };\nint c = ROJO;").size());
    }

    @Test
    void typedefSeUsaComoTipo() {
        assertEquals(0, analizar("typedef struct { int x; } Punto;\nPunto p;\np.x = 1;").size());
    }

    @Test
    void reportaCadaUsoEnSuLinea() {
        List<ErrorSemantico> errores = analizar("a = 1;\nb = 2;");
        assertEquals(2, errores.size());
        assertError(errores.get(0), 1, 1, 1);
        assertError(errores.get(1), 2, 1, 1);
    }

    @Test
    void archivoDeEjemploTieneSeisErrores() throws IOException {
        String codigo = Files.readString(Path.of("src/main/resources/variableNoDeclarada.c"));
        List<ErrorSemantico> errores = analizar(codigo);
        assertEquals(6, errores.size());
        int[] lineas = {7, 16, 17, 18, 24, 26};
        for (int i = 0; i < lineas.length; i++) {
            assertEquals(lineas[i], errores.get(i).getLinea());
        }
    }
}
