package mx.edu.analizador.semantico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import mx.edu.analizador.lexico.Lexer;
import org.junit.jupiter.api.Test;

class ErrorOperacionIncompatibleTest {

    private List<ErrorSemantico> analizar(String codigo) {
        return new ErrorOperacionIncompatible().analizar(new Lexer().analizar(codigo));
    }

    private void assertError(ErrorSemantico error, int linea, int inicio, int fin) {
        assertEquals("Operación entre tipos incompatibles", error.getNombre());
        assertEquals(linea, error.getLinea());
        assertEquals(inicio, error.getInicio());
        assertEquals(fin, error.getFin());
    }



    @Test
    void cadenaPorEnteroEsError() {
        List<ErrorSemantico> errores = analizar("x = \"Hola\" * 5;");
        assertEquals(1, errores.size());
        assertError(errores.get(0), 1, 5, 14);
        assertEquals("No se puede aplicar '*' entre una cadena y un entero: \"Hola\" * 5",
                errores.get(0).getDescripcion());
    }



    @Test
    void divisionConCadenaEsError() {
        assertEquals(1, analizar("10 / \"dos\"").size());
    }

    @Test
    void moduloConRealEsError() {
        assertEquals(1, analizar("7.5 % 2").size());
    }

    @Test
    void operadoresDeBitsConCadenaORealSonError() {
        assertEquals(1, analizar("\"abc\" << 1").size());
        assertEquals(1, analizar("'x' & 2.0").size());
        assertEquals(1, analizar("1 | \"a\"").size());
    }

    @Test
    void sumaDeDosCadenasOCadenaYRealEsError() {
        assertEquals(1, analizar("\"uno\" + \"dos\"").size());
        assertEquals(1, analizar("\"texto\" + 1.5").size());
        assertEquals(1, analizar("1.5 + \"texto\"").size());
    }

    @Test
    void numeroMenosCadenaEsError() {
        assertEquals(1, analizar("3 - \"abc\"").size());
        assertEquals(1, analizar("\"abc\" - 1.5").size());
    }



    @Test
    void operacionesValidasNoDanError() {
        assertEquals(0, analizar("\"Hola\" + 1").size());   // avanza el texto
        assertEquals(0, analizar("1 + \"Hola\"").size());
        assertEquals(0, analizar("'a' * 2").size());        // un carácter es un entero
        assertEquals(0, analizar("'a' + 'b'").size());
        assertEquals(0, analizar("2.5 * 4").size());
        assertEquals(0, analizar("10 % 3").size());
        assertEquals(0, analizar("1 << 3").size());
    }



    @Test
    void variablesNoSeRevisanTodavia() {
        assertEquals(0, analizar("s * 5").size());
    }

    @Test
    void numerosConSignoYParentesisNoSeRevisan() {
        assertEquals(0, analizar("\"Hola\" * -5").size());
        assertEquals(0, analizar("(\"Hola\") * 5").size());
    }

    @Test
    void comparacionesYTernarioNoSeRevisan() {
        assertEquals(0, analizar("5 == \"a\"").size());
        assertEquals(0, analizar("c ? 1 : \"a\"").size());
    }



    @Test
    void reportaCadaErrorEnSuLinea() {
        List<ErrorSemantico> errores = analizar("a = \"x\" * 2;\nb = 4 / \"y\";");
        assertEquals(2, errores.size());
        assertError(errores.get(0), 1, 5, 11);
        assertError(errores.get(1), 2, 5, 11);
    }

    @Test
    void siLaOperacionCruzaDeLineaSeMarcaElOperador() {
        List<ErrorSemantico> errores = analizar("\"x\"\n  * 2");
        assertEquals(1, errores.size());
        assertError(errores.get(0), 2, 3, 3);
    }



    @Test
    void archivoDeEjemploTieneOchoErrores() throws IOException {
        String codigo = Files.readString(Path.of("src/main/resources/operacionIncompatible.c"));
        List<ErrorSemantico> errores = analizar(codigo);
        assertEquals(8, errores.size());
        for (int i = 0; i < errores.size(); i++) {
            assertEquals(8 + i, errores.get(i).getLinea());
        }
        assertTrue(errores.get(0).getDescripcion().contains("\"Hola\" * 5"));
    }
}
