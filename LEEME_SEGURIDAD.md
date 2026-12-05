# BarberGest — instalación y seguridad

Este paquete contiene únicamente archivos nuevos o modificados. Copiar las carpetas `backend` y `sql` sobre las homónimas de la raíz de BarbeGest, aceptando reemplazar los archivos coincidentes. No eliminar la carpeta Java completa. Mantener los otros archivos del proyecto.

## Base de datos existente

1. Detener Tomcat. Hacer un respaldo de estructura, datos y procedimientos de `barberia` mediante Data Export de Workbench (archivo autocontenido fuera del repositorio, con acceso restringido; no subir datos ni hashes a GitHub).
2. Ejecutar `sql/migracion_seguridad.sql` una única vez en Workbench, sin errores. No ejecutar `instalacion_completa.sql` en esta base. La migración mantiene los datos y deja las cuentas previas desactivadas.
3. Confirmar `SHOW CREATE TABLE usuario;` y que siguen existiendo los 25 procedimientos. Si algún comando falla, detenerse y revisar; DDL realiza commits implícitos.
4. Compilar el código actualizado. Para generar una contraseña segura del administrador inicial, abrir una terminal PowerShell real dentro de `backend/barbergest-backend` y ejecutar `java -cp target\classes com.barbergest.seguridad.GenerarHashLocal`. Introducir una contraseña nueva y privada de 15 a 128 caracteres. No enviar el hash ni la contraseña al chat ni guardarlos en el repositorio.
5. En Workbench, ejecutar `CALL registrar_usuario('admin_local', 'PEGAR_HASH_GENERADO', 'ADMIN', NULL);` sustituyendo solo el marcador por el hash real. Elegir un nombre no existente. Alternativamente, activar explícitamente una cuenta existente cuya contraseña sea conocida solo por el administrador: `UPDATE usuario SET rol='ADMIN', id_barbero=NULL, activo=1 WHERE id_usuario=ID_VERIFICADO;` (reemplazar ID_VERIFICADO por el ID real). No activar cuentas de prueba ni usar credenciales compartidas.
6. Desplegar únicamente el WAR actualizado. Login: POST `/api/auth/login` JSON `{"usuario":"admin_local","contrasena":"<clave privada>"}`. Postman guarda la cookie de sesión automáticamente si el cookie jar está habilitado. En POST/PUT/PATCH/DELETE protegidos, añadir el encabezado `X-CSRF-Token` con el valor `csrfToken` de la respuesta de login. No incluir valores reales en colecciones versionadas.
7. Registrar cuentas BARBERO desde una sesión ADMIN mediante POST `/api/auth/registro`, JSON con `usuario`, `contrasena`, `rol`: `BARBERO`, `idBarbero`: ID real. El nombre y la asociación deben ser únicos. GET `/api/auth/sesion` consulta la sesión; POST `/api/auth/logout` con encabezado CSRF la invalida (204).

## Instalación nueva

Ejecutar exclusivamente `sql/instalacion_completa.sql` en un servidor MySQL 8 compatible en el que NO exista la base `barberia`. Detenerse ante cualquier error. No ejecutar además los scripts históricos ni la migración. El script crea las cinco tablas y los 25 procedimientos sin datos iniciales. Crear el administrador inicial con la herramienta local, como arriba. El archivo `autenticacion.sql` actualizado se conserva para referencia y mantenimiento, junto a los otros scripts históricos.

## Permisos previstos

ADMIN: acceso a todos los módulos y registro de usuarios. BARBERO: consulta de barberos y servicios; consulta, registro y edición de clientes compartidos; consulta, creación, actualización y cancelación de sus propias citas; historial y disponibilidad de su propia agenda. No puede eliminar registros ni registrar usuarios. Las cuentas desactivadas no pueden iniciar sesión y las sesiones existentes se rechazan en su siguiente petición. Sesión de 30 minutos de inactividad, cookie HttpOnly, token CSRF por sesión. El acceso local sigue siendo HTTP; en un despliegue público debe configurarse HTTPS, cookie Secure, limitación de intentos de login y permisos mínimos de MySQL. El frontend aún no está integrado con la sesión.

## Validación pendiente

La estructura se revisó estáticamente; falta ejecutar MySQL, compilar con Maven en el entorno local y comprobar funcionamiento y permisos mediante Postman. Las colecciones previas deben adaptarse para iniciar sesión y enviar token en escrituras. No probar eliminaciones con registros reales.
