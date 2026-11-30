#include <stdio.h>

int main(void) {
    int a;
    char *s;
    double d;

    a = "Hola" * 5;
    d = 10 / "dos";
    a = 7.5 % 2;
    a = "abc" << 1;
    s = "uno" + "dos";
    s = "texto" + 1.5;
    a = 3 - "abc";
    a = 'x' & 2.0;

    s = "Hola" + 1;
    a = 'a' * 2;
    d = 2.5 * 4;
    a = 10 % 3;
    a = 1 << 3;


    printf("%d %f\n", a, d);
    return 0;
}
