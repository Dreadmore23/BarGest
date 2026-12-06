# BarberGest — integración del frontend

Base: archivos del ZIP de auditoría, paquetes reorganizados y bloque de seguridad instalado.

## Instalación
Copiar la carpeta `backend` sobre la raíz de BarbeGest, combinando las carpetas y reemplazando únicamente `index.html`, `css/estilos.css` y `js/app.js`. No sustituir `WEB-INF` ni el código Java. Detener Tomcat, compilar con Maven, reemplazar el WAR y eliminar solo el directorio desplegado `barbergest` de webapps antes de reiniciar Tomcat con las variables de entorno de MySQL. Abrir `http://localhost:8080/barbergest/` y actualizar con Ctrl+F5.

## Pruebas manuales
1. En ventana privada, comprobar login incorrecto, luego login ADMIN correcto. Verificar usuario/rol, datos de MySQL y persistencia de la sesión al recargar.
2. Registrar cliente ficticio, editarlo y comprobar en MySQL o Postman. Consultar barberos y servicios. Crear y editar registros ficticios de ambos catálogos si se necesitan.
3. Crear cita ficticia (fecha y hora libres), comprobar disponibilidad, intentar una cita solapada (rechazo 409), reprogramar, cancelar y consultar historial. Crear otra cita y marcarla REALIZADA.
4. Como ADMIN, comprobar eliminación de una cita ficticia y de un registro ficticio sin relaciones. Registrar una cuenta de prueba solo si hace falta. No guardar credenciales en Git.
5. Salir, ingresar con la cuenta de barbero de QA existente y comprobar agenda propia, catálogos de solo lectura, ausencia de opción Usuarios y de botones Eliminar; solo su barbero disponible en el formulario de citas. Salir y verificar regreso al login.
6. Comprobar navegación y formularios en pantalla estrecha.

## Límites
No hay datos de demostración ni almacenamiento de contraseñas/tokens en localStorage. Las cookies de sesión se gestionan por el navegador y el CSRF se envía en memoria. Los permisos efectivos los aplica el backend. El módulo Usuarios solo registra cuentas (la API actual no permite listarlas, editarlas ni deshabilitarlas). La disponibilidad consulta solapamientos, no jornadas laborales. No se incorporan horarios laborales ni precios/duraciones históricos.

Validación realizada: sintaxis con Node.js, correspondencia estática con rutas/campos de Java y referencias de HTML/CSS/JS. Las pruebas de navegación en el entorno de preparación fueron bloqueadas por su política; la ejecución real contra Tomcat y MySQL está pendiente.
