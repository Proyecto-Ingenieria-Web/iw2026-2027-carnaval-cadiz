# Especificación de Requisitos del Sistema (SRS) — Plataforma COAC (E3.2)

## 1. Propósito y Alcance
El sistema tiene como objetivo gestionar de forma integral el Concurso Oficial de Agrupaciones Carnavalescas (COAC) de Cádiz, cubriendo tanto la gestión administrativa y operativa de las ediciones activas (inscripciones, fases, sorteos, actuaciones y puntuaciones) como la consulta pública del concurso y del archivo histórico de agrupaciones, letras y contenido multimedia.

---

## 2. Roles de Usuario y Matriz de Permisos
Se definen los perfiles de usuario con control de acceso basado en roles (RBAC):

1. **Público General (No autenticado):**
   - Consultar el **Portal Público** (`/` y `/portal`), ediciones, calendario de sesiones (`/calendario`) y orden de actuación.
   - Consultar fichas públicas de agrupaciones admitidas (mostrando exclusivamente nombre, apellidos y rol de autores y componentes).
   - Consultar la clasificación oficial publicada (`/clasificacion`).
   - Buscar en el archivo histórico (`/archivo`) y abrir la ficha de cada agrupación (`/archivo/ficha/{id}`).
2. **Representante de Agrupación (`REPRESENTANTE`):**
   - Crear y editar el borrador de inscripción de **sus propias** agrupaciones antes del cierre del plazo de inscripción (`/agrupaciones`).
   - Gestionar el listado de componentes y autores de su agrupación (cumpliendo los límites de integrantes).
   - Enviar la agrupación a revisión de Secretaría.
3. **Secretaría / Personal Municipal (`SECRETARIA`):**
   - Configurar nuevas ediciones del concurso, categorías, modalidades y estructura de fases (`/ediciones`).
   - Validar, admitir o devolver a borrador las inscripciones presentadas (`/revision`).
   - Ejecutar el sorteo del orden de actuación y realizar ajustes manuales (`/sorteo`).
   - Planificar sesiones y asignar agrupaciones admitidas (`/sesiones`).
   - Cerrar cada fase en `/clasificacion`, eligiendo las agrupaciones clasificadas (también en caso de empate).
   - Gestionar cualquier inscripción y corregir sus datos tras el cierre del plazo; cada corrección queda registrada en el log.
   - Dar de alta peñas y asociarlas a las agrupaciones.
   - Catalogar el archivo histórico (`/catalogacion`): agrupaciones antiguas, premios, autores y repertorio.
   - No puntúa: el panel del jurado es exclusivo del rol `JURADO`.
4. **Administrador (`ADMINISTRADOR`):**
   - Crear cuentas, cambiar su nombre y rol, activarlas o desactivarlas y restablecer contraseñas (`/usuarios`).
   - No gestiona el concurso ni puntúa. No puede desactivar su propia cuenta ni quitarse el rol.
5. **Miembro del Jurado (`JURADO`):**
   - Registrar y modificar sus puntuaciones por agrupación y fase (`/jurado`) mientras la fase esté abierta.

Cualquier usuario autenticado puede cambiar su propia contraseña (`/mi-clave`).

---

## 3. Reglas de Negocio (RN)

- **RN-01. Independencia de Categorías:** Las categorías (*Adultos*, *Juveniles*, *Infantiles*) funcionan como concursos independientes a nivel de fases, sorteos, sesiones y clasificaciones, aunque compartan las modalidades (*Chirigota*, *Comparsa*, *Coro*, *Cuarteto*). Una sesión pertenece a una fase y solo admite agrupaciones que participen en ella.
- **RN-02. Configuración Flexible de Fases:** El sistema no fija un número rígido de fases por código. Cada edición define su secuencia ordenada de fases, permitiendo generar fases estándar o añadir fases personalizadas por categoría. En la primera fase participan todas las admitidas; en las siguientes, solo las clasificadas de la anterior. En una fase sin criba pasan todas.
- **RN-03. Control de Modificaciones y Bloqueo Post-Edición:** Antes del inicio del concurso (y dentro del plazo de inscripción), los representantes pueden editar libremente los datos de su agrupación. Enviada la inscripción, cerrado el plazo o finalizada la edición, los datos quedan bloqueados para ellos y solo Secretaría puede corregirlos, de forma registrada.
- **RN-04. Agrupaciones y Entidad Peña:** Una agrupación se identifica por su nombre y edición concreta. De forma **opcional**, puede vincularse a una entidad `Peña` para agrupar su trayectoria a lo largo de distintos años. La peña no forma parte del formulario de inscripción: la asocia Secretaría.
- **RN-05. Privacidad y Protección de Datos:** De los datos personales recabados en la inscripción (nombre, apellidos, DNI, correo electrónico), **únicamente el nombre, los apellidos y el rol** son visibles públicamente en la ficha de la agrupación. El resto de datos son de acceso restringido interno.
- **RN-06. Validación de Límites de Componentes:** El sistema valida automáticamente que el número de integrantes en escena inscritos respete el mínimo y máximo reglamentario según la modalidad antes de permitir el envío a revisión, y también al corregir una agrupación ya admitida.
- **RN-07. Compatibilidad de Participación:** El sistema no bloquea la inscripción de una misma persona en varias agrupaciones de la misma modalidad o categoría.
- **RN-08. Sorteo del Orden de Actuación:** El sistema implementa un generador automático de sorteo aleatorio por edición, categoría y modalidad para asignar el orden de actuación, permitiendo a Secretaría realizar ajustes manuales de posición.
- **RN-09. Visibilidad Progresiva de Puntuaciones:** Las puntuaciones introducidas por el jurado permanecen ocultas durante el transcurso de cada fase. Al cerrarla dejan de ser modificables y se publican únicamente las de las agrupaciones eliminadas; las de las clasificadas siguen ocultas hasta que son eliminadas o se cierra la última fase.
- **RN-10. Archivo Histórico:** Forman el archivo las agrupaciones admitidas de las ediciones finalizadas. Su consulta es pública, con los límites de RN-05, y solo Secretaría lo cataloga. Las letras se guardan como texto; el audio, el vídeo y otros contenidos se enlazan a sitios externos (`http` o `https`) y no se suben ficheros. A las agrupaciones incorporadas directamente al archivo no se les exigen los límites de RN-06, porque sus datos pueden estar incompletos.

---

## 4. Requisitos Funcionales (RF)

### Módulo 1: Configuración de Ediciones y Fases
- **RF-01:** Gestión de ediciones anuales del COAC (año, nombre, fechas de inscripción, estado). *(Implementado)*
- **RF-02:** Configuración dinámica de categorías, modalidades y secuencia de fases por edición (RN-01, RN-02). *(Implementado)*
- **RF-03:** Gestión opcional de `Peñas` para vincular agrupaciones (RN-04). *(Implementado)*

### Módulo 2: Inscripciones y Agrupaciones
- **RF-04:** Formulario de alta y edición de inscripción de agrupación por parte de su representante, incluyendo datos de la agrupación y listado de componentes. *(Implementado)*
- **RF-05:** Validación automática de mínimos y máximos de componentes en escena por modalidad antes de permitir el envío a revisión (RN-06). *(Implementado)*
- **RF-06:** Flujo de revisión de inscripciones por parte de Secretaría (*Borrador* → *Enviada* → *Admitida* / *Devolver a borrador*). *(Implementado)*

### Módulo 3: Sorteo, Sesiones y Actuaciones
- **RF-07:** Ejecución del sorteo automático del orden de actuación por categoría y modalidad, con opción de reordenación manual (RN-08). *(Implementado)*
- **RF-08:** Planificación de sesiones por fecha, hora y fase, asignando las agrupaciones admitidas. *(Implementado)*
- **RF-09:** Vista pública de Portal Público (`/` y `/portal`), calendario de sesiones (`/calendario`) y ficha pública de cada agrupación (filtrando datos privados según RN-05). *(Implementado)*

### Módulo 4: Jurado y Puntuaciones
- **RF-10:** Panel de puntuación para miembros del jurado por fase y agrupación (presentación, pasodobles, cuplés, popurrí, tipo y observaciones) con control de concurrencia optimista (RN-09). *(Implementado)*
- **RF-11:** Cálculo automático de la puntuación media por fase y cierre de fase por Secretaría, con publicación de los resultados de las eliminadas (RN-09). *(Implementado)*

### Módulo 5: Usuarios y permisos
- **RF-14:** Gestión de cuentas por el Administrador: alta, modificación de nombre y rol, activación, desactivación y restablecimiento de contraseña. Las cuentas no se borran, para conservar las inscripciones y puntuaciones asociadas. *(Implementado)*
- **RF-15:** Cambio de la propia contraseña, indicando la actual. *(Implementado)*

### Módulo 6: Archivo Histórico
- **RF-12:** Buscador público del archivo histórico filtrable por edición, categoría, modalidad, agrupación, peña o autor, y también por premio (RN-10). *(Implementado)*
- **RF-13:** Catalogación por Secretaría de agrupaciones de ediciones pasadas, premios, autorías, letras y enlaces externos multimedia (RN-10). *(Implementado)*

---

## 5. Requisitos No Funcionales (RNF)

- **RNF-01 (Stack Tecnológico):** Aplicación monolítica desarrollada en Java 21, Spring Boot 4 y Vaadin 25 (tema Lumo), gestionada con Maven.
- **RNF-02 (Persistencia):** Uso de Spring Data JPA con base de datos en memoria H2 para desarrollo/pruebas y compatibilidad con MySQL 8.4 para despliegue.
- **RNF-03 (Seguridad y Privacidad):** Autenticación y autorización mediante Spring Security integrada con Vaadin. Garantía estricta de no exposición de DNI ni datos de contacto en vistas públicas (RN-05). Al desactivar una cuenta o cambiar su rol, la sesión abierta se cierra en la siguiente petición. En producción solo se crea la cuenta `admin`. La clave de los usuarios iniciales se define con la variable de entorno `COAC_CLAVE_INICIAL` (obligatoria en producción); los datos de demostración se activan con `COAC_DEMO`.
- **RNF-04 (Accesibilidad y Usabilidad):** Interfaz web adaptable a escritorio y dispositivos móviles, con etiquetas `aria-label`, tooltips, estados vacíos en tablas, validación visible de campos obligatorios y acceso directo al Portal Público desde la ruta raíz (`/`).