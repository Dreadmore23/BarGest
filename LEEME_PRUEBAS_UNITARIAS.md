# BarberGest — Pruebas unitarias

## Instalación
1. Copiar `backend` y este README a la raíz del repositorio. Combinar carpetas, sin borrar los archivos de producción.
2. Eliminar únicamente `backend/barbergest-backend/src/test/java/com/barbergest/AppTest.java` (prueba de ejemplo que siempre devuelve true). Puede usarse `git rm` desde la raíz.
3. Desde `backend/barbergest-backend`, ejecutar `mvn -o test` (JUnit 4.13.2 ya está en pom.xml). Si Maven indica que faltan dependencias en caché, probar `mvn test` con conexión a Internet.
4. Revisar `Tests run: 32, Failures: 0, Errors: 0, Skipped: 0` y `BUILD SUCCESS`. Los informes quedan en `target/surefire-reports`.

## Alcance
Los métodos de los Servlet y del filtro son los reales. `HttpPrueba` simula solicitudes y respuestas con proxies de Java, sin añadir dependencias. Los casos de rechazo se detienen antes de consultar la base de datos; los casos de sesión usan una sesión simulada. Las cuatro pruebas de contraseña ejecutan el algoritmo PBKDF2 real. No se prueba la conexión JDBC ni la ejecución de procedimientos almacenados, el inicio de sesión válido contra MySQL, el CSRF con sesión real ni la concurrencia. Esas son pruebas de integración/sistema, complementarias a las realizadas en Postman y el navegador. No es necesario desplegar el WAR ni iniciar MySQL o Tomcat para ejecutar estas pruebas.

## Casos preparados
- ClienteApiServletTest: 3
- BarberoApiServletTest: 3
- ServicioApiServletTest: 4
- CitaApiServletTest: 5
- AgendaApiServletTest: 4
- AuthServletTest: 6
- FiltroSeguridadTest: 3
- SeguridadContrasenaTest: 4

Total: 32 pruebas. No contienen contraseñas reales, tokens ni identificadores de registros reales.
