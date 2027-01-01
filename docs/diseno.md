# Diseño y construcción (E3.3)

Describe cómo está construida la plataforma del COAC y por qué. Los requisitos y las reglas de negocio (RN) que se citan están en [requisitos.md](requisitos.md).

## 1. Visión general

La aplicación es un **monolito en capas** escrito en Java 21 con Spring Boot 4 y Vaadin 25. La interfaz se programa en Java y se ejecuta en el servidor: el navegador solo recibe lo que se muestra, por lo que los datos privados no llegan al cliente salvo que una vista los pinte.

Los diagramas siguen el modelo **C4**: contexto, contenedores y componentes.

### 1.1. Nivel 1: contexto

```mermaid
flowchart TB
    publico["<b>Público general</b><br/>Aficionados, prensa e investigadores"]
    representante["<b>Representante</b><br/>Inscribe sus agrupaciones"]
    jurado["<b>Jurado</b><br/>Puntúa las actuaciones"]
    secretaria["<b>Secretaría</b><br/>Gestiona el concurso"]
    admin["<b>Administrador</b><br/>Gestiona las cuentas"]

    coac["<b>Plataforma COAC</b><br/>Gestión del concurso y consulta pública"]

    publico -->|"Consulta el concurso y el archivo histórico"| coac
    representante -->|"Presenta inscripciones"| coac
    jurado -->|"Registra puntuaciones"| coac
    secretaria -->|"Organiza el concurso y cataloga el archivo"| coac
    admin -->|"Crea usuarios y asigna roles"| coac
```

El sistema no depende de ningún servicio externo. El archivo histórico contiene enlaces a otros sitios, pero la aplicación no los consulta.

### 1.2. Nivel 2: contenedores

```mermaid
flowchart TB
    usuario["<b>Usuario</b><br/>Cualquier rol"]
    navegador["<b>Cliente web</b><br/>Navegador · componentes Vaadin"]
    app["<b>Aplicación</b><br/>Java 21 · Spring Boot 4 · Vaadin 25<br/>JAR ejecutable"]
    bd[("<b>Base de datos</b><br/>MySQL 8.4 en producción<br/>H2 en memoria en desarrollo y pruebas")]

    usuario -->|"Usa"| navegador
    navegador <-->|"HTTP y WebSocket"| app
    app -->|"JDBC · Spring Data JPA"| bd
```

El estado de la interfaz vive en la sesión del servidor, así que el despliegue previsto usa una única instancia.

### 1.3. Nivel 3: componentes de la aplicación

```mermaid
flowchart TB
    subgraph app["Aplicación · es.uca.iw"]
        security["<b>security</b><br/>Configuración de acceso, inicio de sesión<br/>y revocación de sesiones"]
        ui["<b>ui</b><br/>Vistas Vaadin y menú"]
        service["<b>service</b><br/>Casos de uso, permisos y transacciones"]
        repository["<b>repository</b><br/>Repositorios Spring Data JPA"]
        domain["<b>domain</b><br/>Entidades, enumerados y reglas propias"]
        config["<b>config</b><br/>Reloj y datos iniciales"]
    end
    bd[("Base de datos")]

    security --> ui
    security --> repository
    ui --> service
    ui --> domain
    service --> repository
    service --> domain
    repository --> domain
    repository --> bd
    config --> service
    config --> repository
```

Dos reglas se comprueban automáticamente con ArchUnit en `ArchitectureTest`: las vistas no acceden a los repositorios y no hay ciclos entre paquetes.

## 2. Capas y responsabilidades

| Paquete | Responsabilidad | Clases principales |
| :--- | :--- | :--- |
| `ui` | Mostrar datos, recoger la entrada y avisar de los errores. No contiene reglas de negocio. | `PortalPublicoView`, `AgrupacionesView`, `JuradoView`, `ClasificacionView`, `ArchivoHistoricoView`, `UsuariosView` |
| `service` | Casos de uso, control de propiedad de los datos y transacciones. | `AgrupacionService`, `FaseService`, `PuntuacionService`, `SesionService`, `SorteoService`, `EdicionService`, `ArchivoService`, `UsuarioService` |
| `domain` | Entidades y reglas que dependen solo de sus datos. | `Agrupacion.cumpleLimitesModalidad()`, `Edicion.esEditablePorRepresentantes()`, `Fase.cerrar()` |
| `repository` | Consultas, con las asociaciones necesarias ya cargadas. | Una interfaz por entidad |
| `security` | Autenticación, protección de rutas y cierre de sesiones revocadas. | `SecurityConfig`, `UserDetailsServiceImpl`, `FiltroCuentaVigente` |
| `config` | Reloj de la aplicación y datos iniciales. | `RelojConfig`, `DataInitializer` |

## 3. Modelo de datos

```mermaid
erDiagram
    EDICION ||--o{ FASE : "se divide en"
    EDICION ||--o{ AGRUPACION : "recibe"
    EDICION ||--o{ SESION : "programa"
    PENA |o--o{ AGRUPACION : "agrupa"
    USUARIO |o--o{ AGRUPACION : "representa"
    AGRUPACION ||--o{ PARTICIPANTE : "se compone de"
    AGRUPACION ||--o{ MATERIAL_HISTORICO : "repertorio"
    FASE |o--o{ SESION : "tiene"
    SESION }o--o{ AGRUPACION : "actúan"
    FASE }o--o{ AGRUPACION : "clasificadas"
    AGRUPACION ||--o{ PUNTUACION : "obtiene"
    FASE ||--o{ PUNTUACION : "en"

    EDICION {
        int anio UK
        string nombre
        enum estado
        date fechaInicioInscripcion
        date fechaFinInscripcion
    }
    FASE {
        string nombre
        int orden
        enum categoria
        boolean conCriba
        boolean cerrada
    }
    AGRUPACION {
        string nombre
        string localidad
        enum categoria
        enum modalidad
        enum estado
        int ordenActuacion
        enum premio
        boolean historica
    }
    MATERIAL_HISTORICO {
        enum tipo
        string titulo
        string texto
        string enlace
    }
    PARTICIPANTE {
        string nombre "público"
        string apellidos "público"
        enum rol "público"
        string dni "privado"
        string email "privado"
        string telefono "privado"
    }
    PENA {
        string nombre UK
        string localidad
        string descripcion
    }
    SESION {
        string nombre
        date fecha
        time hora
    }
    PUNTUACION {
        string juradoUsername
        double presentacion
        double pasodobles
        double cuples
        double popurri
        double tipo
        string observaciones
        boolean publicada
    }
    USUARIO {
        string username UK
        string passwordHash
        string nombreCompleto
        enum rol
        boolean activo
    }
```

Restricciones de unicidad en la base de datos:

- **Agrupación:** edición, categoría, modalidad y nombre.
- **Fase:** edición, categoría y orden.
- **Puntuación:** agrupación, fase y jurado, es decir, una nota por jurado en cada fase.

`PUNTUACION` guarda el nombre de usuario del jurado, no una clave ajena. Las cuentas no se pueden borrar ni renombrar, por lo que la referencia no se pierde.

## 4. Comportamiento

### 4.1. Estados de una inscripción

```mermaid
stateDiagram-v2
    [*] --> BORRADOR : el representante la crea en plazo
    BORRADOR --> PENDIENTE_REVISION : enviar a revisión (RN-06)
    PENDIENTE_REVISION --> ADMITIDA : Secretaría admite
    PENDIENTE_REVISION --> BORRADOR : Secretaría devuelve para corregir
    ADMITIDA --> [*]
```

El representante solo modifica borradores dentro del plazo. En cualquier otro caso corrige Secretaría, y la corrección queda en el log (RN-03). El estado `RECHAZADA` existe en el modelo, pero el flujo actual no lo usa: las inscripciones no válidas se devuelven a borrador.

### 4.2. Cierre de una fase

Es la operación central del concurso: decide quién sigue y qué puntuaciones se hacen públicas (RN-09).

```mermaid
sequenceDiagram
    actor S as Secretaría
    participant V as ClasificacionView
    participant P as PuntuacionService
    participant F as FaseService
    participant BD as Base de datos

    S->>V: Cerrar fase
    V->>P: obtenerResultadoProvisional(fase)
    P-->>V: Medias de todas las participantes
    S->>V: Marca las clasificadas y confirma
    V->>F: cerrar(fase, clasificadas)
    F->>F: Comprueba orden de fases y participantes
    F->>BD: Fase cerrada y clasificadas guardadas
    F->>BD: Publica las notas de las eliminadas
    F-->>V: Cierre confirmado
```

Todo ocurre en una transacción: si algo falla, no se cierra la fase ni se publica nada. Según el tipo de fase:

| Fase | Quién pasa | Qué se publica |
| :--- | :--- | :--- |
| Con criba | Las que marca Secretaría | Las notas de las eliminadas, también las de fases anteriores |
| Sin criba (por ejemplo, un primer pase) | Todas | Nada |
| Última | Ninguna | Todas las notas de la categoría |

### 4.3. Archivo histórico

No hay una copia de los datos: al pasar una edición a `FINALIZADA`, sus agrupaciones admitidas aparecen en el archivo (RN-10). Secretaría completa después los premios y el repertorio. Para las ediciones anteriores a la plataforma, crea la edición como finalizada y añade sus agrupaciones, que quedan marcadas con `historica`.

La búsqueda combina filtros opcionales con una `Specification` (`FiltroArchivo`) y se pagina en la base de datos, de modo que solo se leen las filas visibles.

## 5. Seguridad

La protección se aplica en tres niveles:

1. **Ruta:** cada vista declara quién entra con `@AnonymousAllowed`, `@PermitAll` o `@RolesAllowed`.
2. **Servicio:** `AgrupacionService` comprueba que la agrupación sea del representante que la pide. Una ajena se trata como inexistente, para no revelar que existe. `UsuarioService` exige el rol Administrador y la catalogación de `ArchivoService`, el de Secretaría.
3. **Sesión:** `FiltroCuentaVigente` comprueba en cada petición que la cuenta siga activa y con el mismo rol; si no, cierra la sesión.

Además:

- Las contraseñas se guardan cifradas con BCrypt.
- La ficha pública usa `ComponentePublico`, un registro que solo contiene nombre, apellidos y rol (RN-05).
- Los enlaces del archivo solo admiten `http` y `https`, para impedir que uno ejecute código en el navegador; las letras se muestran como texto, nunca como HTML.
- Ninguna credencial está en el repositorio: se leen de variables de entorno (véase [despliegue.md](despliegue.md)).

La matriz de permisos por rol está en el apartado 2 de [requisitos.md](requisitos.md).

## 6. Tácticas de calidad

| Atributo | Táctica | Dónde | Verificación |
| :--- | :--- | :--- | :--- |
| Seguridad | Acceso por rol a cada vista | `@RolesAllowed` en `ui` | Recorrido manual con cada rol |
| Seguridad | Acceso solo a los datos propios | `AgrupacionService` | `AgrupacionServiceTest` |
| Seguridad | Revocación de sesiones | `FiltroCuentaVigente` | `FiltroCuentaVigenteTest` |
| Seguridad | Métricas internas solo para el Administrador | `SecurityConfig` | `AccesoActuatorIT` |
| Seguridad | Gestión de cuentas solo por el Administrador | `UsuarioService` | `UsuarioServiceIT` |
| Seguridad | Validación de los enlaces externos | `MaterialHistorico` | `ArchivoServiceIT` |
| Fiabilidad | Transacciones en los servicios | `@Transactional` | `PuntuacionServiceIT` prueba el cierre de fase completo |
| Fiabilidad | Bloqueo optimista con `@Version` | Entidades principales | `ConcurrenciaIT` |
| Eficiencia | Asociaciones `LAZY` y carga explícita con `@EntityGraph` | `repository` | `RendimientoConsultasIT` |
| Eficiencia | Búsqueda paginada en la base de datos | `ArchivoService` | `ArchivoServiceIT` y `RendimientoConsultasIT`; tiempos en [pruebas.md](pruebas.md) |
| Mantenibilidad | Reglas de arquitectura ejecutables | `ArchitectureTest` | Falla la compilación si se incumplen |
| Fiabilidad | Migraciones versionadas y validación del esquema | Flyway, `db/migration` | `EsquemaMySqlIT` |
| Mantenibilidad | Cobertura mínima del 80 % en los servicios | JaCoCo, `pom.xml` | Falla la compilación si baja |
| Mantenibilidad | Actualización de dependencias | `dependabot.yml` | Pull Requests mensuales con las pruebas pasadas |
| Seguridad | Análisis estático del código | CodeQL en GitHub | Se ejecuta en cada Pull Request |
| Mantenibilidad | Integración continua | `build-and-test.yml` | Se ejecuta en cada Pull Request |
| Usabilidad | Etiquetas `aria-label`, ayudas, estados vacíos y regiones vivas | `ui` | Revisión manual |

**Problema corregido:** las tablas de inscripción y de revisión consultaban los componentes en escena fila a fila (consulta N+1). Ahora se cuentan todos en una sola consulta, `contarPorAgrupacion`.

## 7. Decisiones de diseño

| Decisión | Alternativa | Motivo |
| :--- | :--- | :--- |
| Monolito en capas | Microservicios | Equipo de dos personas y un único dominio; se despliega un solo JAR. |
| Paquetes por capa | Paquetes por funcionalidad | El dominio es pequeño y las capas se comprueban con ArchUnit. Con más módulos convendría agrupar por funcionalidad. |
| Fases configurables por edición | Fases fijas en el código | El formato ha cambiado con los años, según confirmó el cliente (RN-02). |
| Secretaría elige las clasificadas | Corte automático por puntuación | Permite resolver los empates según la decisión del jurado. |
| Peña fuera de la inscripción | Campo del formulario | El cliente indicó que es un dato opcional que no se formaliza en la inscripción (RN-04). |
| Archivo sobre las mismas entidades | Tablas históricas separadas | Evita duplicar datos y el traspaso al cerrar una edición. |
| Enlaces externos para audio y vídeo | Subir ficheros | Evita almacenar contenido pesado y con derechos de autor. |
| Desactivar cuentas | Borrarlas | Se conservan las inscripciones y puntuaciones asociadas. |
| `Clock` inyectado | `LocalDate.now()` directo | Los plazos usan la hora de Madrid aunque el servidor esté en UTC, y se pueden probar con una fecha fija. |
| Migraciones con Flyway en producción | `ddl-auto=update` | Cada cambio del esquema queda revisado y es repetible; Hibernate no altera tablas por su cuenta. |
| Tema Lumo | Tema Aura | Las vistas usan las utilidades y variables de Lumo. |

## 8. Estructura del repositorio

```text
.github/             Integración continua, releases y plantillas de issues
docs/                Documentación del proyecto
src/main/java/       Código de la aplicación (es.uca.iw)
src/main/resources/  Configuración y migraciones de la base de datos
src/test/java/       Pruebas unitarias (*Test) y de integración (*IT)
Dockerfile           Imagen de contenedor, alternativa al JAR
pom.xml              Dependencias y construcción
```
