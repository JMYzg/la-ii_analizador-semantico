#include <stdio.h>
#define MAX 5

int global = 1;

int sumar(int a, int b) {
    return a + b + extra;           /* e1 'extra' no esta declarada */
}

int main(void) {
    int x = 3, y;
    int arreglo[MAX];
    char *texto = "hola";

    x = 10;                         /* correcto */
    y = x + z;                      /* e2 'z' no esta declarada */
    contador = 0;                   /* e3 'contador' no esta declarada */
    printf("%d\n", w);              /* e4 'w' no esta declarada */

    for (int i = 0; i < MAX; i++) {
        arreglo[i] = i + global;    /* correcto */
    }

    total = sumar(x, y);            /* e5 'total' no esta declarada */

    k = 7;                          /* e6 se usa antes de declararse */
    int k;
    k = 8;                          /* correcto: ya esta declarada */

    printf("%s %d\n", texto, y);    /* correcto */
    return 0;
}
