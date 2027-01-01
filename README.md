# iw2026-2027-carnaval-cadiz

## Gestión del Concurso y Archivo Histórico del Carnaval de Cádiz
Plataforma web de código abierto desarrollada en el marco de la asignatura **Ingeniería Web** (Grado en Ingeniería Informática, Universidad de Cádiz, curso 2026/2027).

### Descripción
El sistema consta de dos áreas principales:
- **Front-office:** Portal público (`/` y `/portal`) para aficionados, prensa e investigadores con información de la edición en curso, fichas públicas de agrupaciones, calendario de sesiones y clasificación oficial publicada.
- **Back-office:** Herramientas internas de gestión para Administrador, Secretaría, jurado y representantes de agrupaciones (usuarios, ediciones, fases, inscripciones, revisión, sorteo, sesiones y puntuaciones con control de visibilidad RN-09).

## Equipo de desarrollo
- **Juan Manuel Corchado Monje** (`@JuanCorchaMon`) — Product Owner y desarrollo
- **José María Fernández Salcedo** (`@JosemaFersal`) — Scrum Master y desarrollo

### Stack Tecnológico
- **Backend:** Java 21, Spring Boot 4, Spring Data JPA, Spring Security
- **Frontend:** Vaadin 25 (Flow, tema Lumo)
- **Base de datos:** H2 (desarrollo/pruebas) y MySQL 8.4 (producción)
- **Construcción y CI/CD:** Apache Maven (`./mvnw`) y GitHub Actions

### Arranque rápido en local
Solo hace falta Java 21. La base de datos de desarrollo es H2 en memoria.

```bash
git clone https://github.com/Proyecto-Ingenieria-Web/iw2026-2027-carnaval-cadiz.git
cd iw2026-2027-carnaval-cadiz
export COAC_CLAVE_INICIAL=...    # PowerShell: $env:COAC_CLAVE_INICIAL = "..."
./mvnw spring-boot:run           # Windows: .\mvnw.cmd spring-boot:run
```

La aplicación se abre en `http://localhost:8080` con datos de demostración. Los usuarios `admin`, `secretaria`, `rep` y `jurado` entran con la contraseña elegida en `COAC_CLAVE_INICIAL`. Si no se define, se genera una aleatoria que aparece en el log.

Para ejecutar todas las pruebas: `./mvnw verify`.

### Documentación
- [Plan de proyecto](docs/plan-proyecto.md)
- [Requisitos](docs/requisitos.md)
- [Diseño y construcción](docs/diseno.md)
- [Pruebas](docs/pruebas.md)
- [Despliegue y operaciones](docs/despliegue.md)
