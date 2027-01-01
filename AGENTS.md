# Instrucciones para agentes de IA

## Contexto y Stack Tecnológico
- Proyecto de Ingeniería Web (UCA 2026/2027): plataforma de gestión del Concurso Oficial de Agrupaciones Carnavalescas (COAC) y archivo histórico del Carnaval de Cádiz.
- Stack tecnológico: Java 21, Spring Boot 4 (Jakarta EE), Vaadin 25 (Flow con tema Lumo), Spring Data JPA, Spring Security y Apache Maven (construcción y pruebas mediante `./mvnw` o `.\mvnw.cmd`).
- Base de datos: H2 en desarrollo y pruebas; MySQL 8.4 en despliegue de producción.

## Convenciones de Código y Arquitectura
- Idioma: Todo el código de dominio, mensajes al usuario, comentarios y documentación en `docs/` deben redactarse en español.
- Paquetes: Organización en capas bajo el paquete raíz `es.uca.iw` (`domain/`, `repository/`, `service/`, `ui/`, `security/`, `config/`).
- Java 21 Moderno: Usar `jakarta.*` (nunca `javax.*`), `record` para DTOs y objetos valor inmutables, `Optional` solo como tipo de retorno, y programación funcional con Streams cuando mejore la legibilidad. No usar características *preview* ni de Java 22–25.
- Spring Boot: Inyección de dependencias siempre por constructor con atributos `private final` (prohibido `@Autowired` en atributos). Servicios anotados con `@Transactional(readOnly = true)` a nivel de clase y `@Transactional` en métodos de escritura.
- Spring Data JPA: Enumerados con `@Enumerated(EnumType.STRING)` y asociaciones `@ManyToOne(fetch = FetchType.LAZY)`.
- Vaadin 25: Vistas anotadas con `@Route` y `@PageTitle`, control de acceso con `@AnonymousAllowed`, `@PermitAll` o `@RolesAllowed`, tema Lumo y `LumoUtility` para utilidades de estilo. Mantener `PortalPublicoView` como ruta raíz (`""`, con alias `"portal"`).
- Accesibilidad y UX: Incluir `aria-label`, `tooltipText`, `setRequiredIndicatorVisible(true)` en campos obligatorios, `setEmptyStateText` en todos los `Grid`, regiones vivas (`role="status"`) en contadores dinámicos y layouts adaptables con `FlexLayout`.

## Guardarraíles y Flujo de Trabajo
- Seguridad: Nunca leer, generar ni incluir contraseñas, tokens o credenciales en el repositorio; usar siempre variables de entorno.
- Bases de datos: No ejecutar comandos destructivos ni consultas contra bases de datos compartidas o de producción.
- Control de versiones: No ejecutar `git commit` ni `git push` de forma autónoma; todo cambio propuesto debe ser revisado por un miembro del equipo humano e integrado vía Pull Request.
- Documentación: Mantener actualizada la documentación en formato Markdown dentro de `docs/` junto con cada cambio funcional.