# Especificación de Requisitos del Sistema (SRS) — Plataforma COAC

## 1. Propósito y Alcance
El sistema tiene como objetivo gestionar de forma integral el Concurso Oficial de Agrupaciones Carnavalescas (COAC) de Cádiz, cubriendo tanto la gestión administrativa y operativa de las ediciones activas (inscripciones, fases, sorteos, actuaciones y puntuaciones) como la consulta pública del archivo histórico de agrupaciones, letras y contenido multimedia.

---

## 2. Roles de Usuario y Matriz de Permisos (Propuesta del Equipo)
En respuesta a la cuestión 10, se definen cinco perfiles de usuario con control de acceso basado en roles (RBAC):

1. **Público General (No autenticado):**
   * Consultar ediciones, calendario de sesiones y orden de actuación.
   * Consultar fichas públicas de agrupaciones (mostrando exclusivamente nombre y apellidos de autores y componentes).
   * Consultar puntuaciones publicadas (únicamente de agrupaciones eliminadas tras cada fase y clasificación final).
   * Consultar el archivo histórico (letras, enlaces a audios/vídeos y peñas asociadas).
2. **Representante de Agrupación:**
   * Crear y editar el borrador de inscripción de su agrupación antes del cierre del plazo de inscripción.
   * Gestionar el listado de componentes y autores de su agrupación (cumpliendo los límites de integrantes).
   * Solicitar modificaciones excepcionales una vez cerrado el plazo o finalizada la edición (requiere aprobación).
   * Proponer contenido multimedia (letras, enlaces de audio/vídeo) para la ficha histórica de su agrupación.
3. **Personal Municipal (Gestor del Concurso):**
   * Configurar nuevas ediciones del concurso (categorías, modalidades y estructura de fases).
   * Validar, aprobar o rechazar inscripciones presentadas por los representantes.
   * Ejecutar/registrar el sorteo del orden de actuación y configurar las sesiones.
   * Moderar y aprobar aportaciones al archivo histórico.
4. **Miembro del Jurado:**
   * Registrar y modificar sus puntuaciones por agrupación, pase y modalidad de copla dentro de las fases activas.
   * Firmar/cerrar el acta de puntuación de una fase (impidiendo modificaciones posteriores por su parte).
5. **Administrador del Sistema:**
   * Gestión total de usuarios, asignación de roles y permisos.
   * Desbloqueo controlado y auditoría de ediciones cerradas o datos históricos para corrección de erratas.

---

## 3. Reglas de Negocio (RN)

* **RN-01. Independencia de Categorías:** Las categorías (*Adultos*, *Juveniles*, *Infantiles*) funcionan como concursos independientes a nivel de fases, sorteos, sesiones y clasificaciones, aunque compartan las modalidades (*Chirigota*, *Comparsa*, *Coro*, *Cuarteto*).
* **RN-02. Configuración Flexible de Fases:** El sistema no fijará un número rígido de fases por código. Cada edición definirá su secuencia ordenada de fases:
  * *Configuración habitual Cantera (Infantiles/Juveniles):* 2 fases (Semifinales, Final).
  * *Configuración habitual Adultos:* 4 fases (Clasificatorias, Cuartos de Final, Semifinales, Final).
  * *Soporte histórico/excepcional:* Permite configurar fases con múltiples pases sin criba intermedia (ej. *Semifinales - Pase 1* y *Semifinales - Pase 2*) o suprimir fases según el volumen de inscritos.
* **RN-03. Control de Modificaciones y Bloqueo Post-Edición:**
  * Antes del inicio del concurso (y dentro del plazo de inscripción), los representantes pueden editar libremente los datos de su agrupación.
  * Iniciado el concurso o finalizada la edición, los datos quedan bloqueados en modo lectura. Cualquier corrección posterior solo podrá realizarse de forma controlada por el *Administrador* o *Personal Municipal* autorizado, dejando registro de auditoría (usuario, fecha y motivo).
* **RN-04. Agrupaciones y Entidad Peña:** Una agrupación se identifica por su nombre y edición concreta. De forma **opcional**, puede vincularse a una entidad `Peña` (o colectivo histórico) para agrupar su trayectoria a lo largo de distintos años, sin que este dato sea obligatorio para formalizar la inscripción.
* **RN-05. Privacidad y Protección de Datos (Cantera y Adultos):** De los datos personales recabados en la inscripción (nombre, apellidos, DNI, fecha de nacimiento, teléfono y correo electrónico), **únicamente el nombre y los apellidos** serán visibles públicamente en la ficha de la agrupación. El resto de datos serán de acceso restringido interno (especialmente crítico para menores en categorías Infantil y Juvenil).
* **RN-06. Validación de Límites de Componentes:** El sistema validará automáticamente que el número de integrantes inscritos respete el mínimo y máximo reglamentario según la modalidad (ej. Cuartetos: 3-5; Chirigotas/Comparsas: límites establecidos en bases; Coros: límites establecidos en bases).
* **RN-07. Compatibilidad de Participación:** El sistema **no bloqueará** la inscripción de una misma persona en varias agrupaciones de la misma modalidad o categoría (quedando bajo responsabilidad administrativa según las bases vigentes).
* **RN-08. Sorteo del Orden de Actuación (Decisión de Equipo):** El sistema implementará un generador automático de sorteo aleatorio por categoría y modalidad para asignar el orden de actuación en la fase inicial, permitiendo al *Personal Municipal* realizar ajustes manuales justificados antes de publicar el calendario oficial de sesiones.
* **RN-09. Visibilidad Progresiva de Puntuaciones y Desempates:**
  * Las puntuaciones introducidas por el jurado permanecen ocultas durante el transcurso de cada fase.
  * Al cerrarse una fase, se publican **exclusivamente las puntuaciones de las agrupaciones eliminadas**. Las puntuaciones de las agrupaciones clasificadas permanecen secretas hasta que queden eliminadas o finalice la Gran Final.
  * *Simplificación de puntuación y desempate (Decisión de Equipo):* Cada jurado puntúa los distintos tipos de pieza (presentación, pasodobles/tangos, cuplés, popurrí/tema libre) según los baremos configurados en la edición. En caso de empate en el corte de clasificación, se resolverá automáticamente atendiendo a la mayor puntuación en la pieza principal de la modalidad (pasodoble/tango/parodia) y, de persistir, por voto de calidad/decisión registrada por el presidente del jurado.
* **RN-10. Gestión del Archivo Histórico y Multimedia (Decisión de Equipo):**
  * Los usuarios autenticados (representantes y aficionados registrados) pueden proponer letras de coplas y enlaces a recursos multimedia, quedando en estado `PENDIENTE_MODERACION` hasta su aprobación por *Personal Municipal*.
  * Para optimizar el almacenamiento y respetar derechos de autor, los audios y vídeos **no se subirán como ficheros binarios al servidor**, sino que se almacenarán como **URLs externas validadas** (YouTube, Spotify, etc.), mientras que las letras sí se almacenarán en texto estructurado en la base de datos.

---

## 4. Requisitos Funcionales (RF)

### Módulo 1: Configuración de Ediciones y Fases
* **RF-01:** Gestión (CRUD) de ediciones anuales del COAC (año, fechas de inscripción, estado: *Planificación*, *En Curso*, *Finalizada*).
* **RF-02:** Configuración dinámica de categorías, modalidades y secuencia de fases por edición (RN-01, RN-02).
* **RF-03:** Gestión opcional de `Peñas` para vincular agrupaciones históricas (RN-04).

### Módulo 2: Inscripciones y Agrupaciones
* **RF-04:** Formulario de alta y edición de inscripción de agrupación por parte de su representante, incluyendo datos de la agrupación, autoría (letra/música) y listado de componentes.
* **RF-05:** Validación automática de mínimos y máximos de componentes por modalidad antes de permitir el envío de la inscripción (RN-06).
* **RF-06:** Flujo de revisión de inscripciones por parte del Personal Municipal (*Borrador* → *Enviada* → *Aprobada* / *Subsanación*).
* **RF-07:** Bloqueo automático de edición al iniciar el concurso y mecanismo de desbloqueo/edición auditada para perfiles autorizados (RN-03).

### Módulo 3: Sorteo, Sesiones y Actuaciones
* **RF-08:** Ejecución del sorteo automático del orden de actuación por categoría y modalidad, con opción de reordenación manual previa a la publicación (RN-08).
* **RF-09:** Planificación de sesiones por fecha y fase, asignando las actuaciones correspondientes.
* **RF-10:** Vista pública de calendario de sesiones y ficha pública de cada agrupación (filtrando datos privados según RN-05).

### Módulo 4: Jurado y Puntuaciones
* **RF-11:** Panel de puntuación para miembros del jurado por sesión y agrupación, parametrizado según las piezas de cada modalidad (RN-09).
* **RF-12:** Cálculo automático de totales por fase y resolución de empates según criterios configurados (RN-09).
* **RF-13:** Publicación selectiva de resultados al cierre de cada fase: publicación automática de puntuaciones solo para agrupaciones no clasificadas y ocultación de las clasificadas hasta el final del concurso (RN-09).

### Módulo 5: Archivo Histórico
* **RF-14:** Buscador público del archivo histórico filtrable por edición, categoría, modalidad, agrupación, peña o autor.
* **RF-15:** Envío de propuestas de letras y enlaces externos (YouTube/Spotify) por usuarios autenticados y cola de moderación para Personal Municipal (RN-10).

---

## 5. Requisitos No Funcionales (RNF)

* **RNF-01 (Stack Tecnológico):** Aplicación monolítica desarrollada en Java 21, Spring Boot 4 y Vaadin 25 (tema Aura), gestionada con Maven.
* **RNF-02 (Persistencia):** Uso de Spring Data JPA con base de datos en memoria H2 para desarrollo/pruebas y compatibilidad con MySQL para despliegue.
* **RNF-03 (Seguridad y Privacidad):** Autenticación y autorización mediante Spring Security integrada con Vaadin. Garantía estricta de no exposición de DNI, fechas de nacimiento ni datos de contacto en vistas públicas o APIs (RN-05).
* **RNF-04 (Trazabilidad):** Registro de auditoría en modificaciones excepcionales de datos cerrados (usuario, timestamp y motivo del cambio).
* **RNF-05 (Usabilidad y Responsividad):** Interfaz web adaptable a escritorio y dispositivos móviles para consulta pública de sesiones y resultados.
