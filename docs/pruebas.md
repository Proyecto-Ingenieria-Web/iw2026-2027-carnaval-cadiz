# Pruebas (E3.4)

## 1. Estrategia

| Nivel | Herramientas | Qué comprueba | Cuándo se ejecuta |
| :--- | :--- | :--- | :--- |
| Unitarias | JUnit, Mockito, AssertJ | Una clase aislada | `./mvnw test` |
| Persistencia y servicio | `@DataJpaTest`, `@SpringBootTest`, H2 | Consultas, reglas de negocio y transacciones | `./mvnw test` y `./mvnw verify` |
| Base de datos de producción | Flyway, MySQL 8.4 | Que las migraciones se aplican y coinciden con las entidades | En GitHub Actions |
| Vistas | Pruebas de Vaadin sin navegador | Que cada rol abre sus pantallas y ve sus datos | `./mvnw verify` |
| Arquitectura | ArchUnit | Capas y ausencia de ciclos | `./mvnw test` |
| Aceptación | Recorrido manual | Los flujos completos en el navegador | Antes de fusionar |

Las clases `*Test` las ejecuta Surefire en la fase `test`; las `*IT`, Failsafe en la fase `verify`. Las pruebas de servicio hacen *rollback* al terminar, por lo que son independientes entre sí.

## 2. Cómo ejecutarlas

```bash
./mvnw test                                   # rápidas
./mvnw verify                                 # todas, como en la integración continua
./mvnw test -Dtest=AgrupacionServiceTest      # una clase
```

En Windows se usa `.\mvnw.cmd`. No hace falta base de datos ni configuración previa.

`EsquemaMySqlIT` se omite en local salvo que `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` apunten a un MySQL 8.4. Escribe datos de demostración, así que debe ser una base de datos desechable.

GitHub Actions ejecuta `./mvnw -B verify` en cada Pull Request y en cada cambio de `main`.

## 3. Inventario

| Clase | Pruebas | Qué cubre |
| :--- | :---: | :--- |
| `ArchitectureTest` | 2 | Las vistas no usan repositorios; no hay ciclos entre paquetes |
| `AgrupacionRepositoryTest` | 1 | Guardado en cascada y límites de modalidad |
| `EdicionRepositoryTest` | 1 | Edición con fases por categoría y búsqueda de peñas |
| `AgrupacionServiceTest` | 4 | Envío a revisión, propiedad, plazo y correcciones de Secretaría |
| `PuntuacionServiceTest` | 6 | Rango de las notas y cálculo de la media |
| `SesionServiceTest` | 3 | Asignación, separación de categorías y fase obligatoria |
| `SorteoServiceTest` | 1 | Posiciones únicas y ajuste manual |
| `FiltroCuentaVigenteTest` | 3 | Revocación de la sesión al desactivar la cuenta o cambiar el rol |
| `PuntuacionServiceIT` | 4 | Cierre de fase y publicación de puntuaciones |
| `ArchivoServiceIT` | 11 | Filtros, paginación, visibilidad, enlaces no seguros y permisos del archivo |
| `UsuarioServiceIT` | 10 | Alta, validación, permisos y cambio de contraseña |
| `EsquemaMySqlIT` | 2 | Migración, datos de demostración, búsqueda en el archivo y letra de longitud máxima en MySQL |
| `AccesoActuatorIT` | 2 | Estado público sin detalles; métricas solo para el Administrador |
| `VistasIT` | 8 | Vistas principales con cada rol sobre los datos de demostración |
| **Total** | **58** | Todas correctas a 1 de enero de 2027 |

## 4. Trazabilidad con las reglas de negocio

| Regla | Prueba |
| :--- | :--- |
| RN-01 Categorías independientes | `SesionServiceTest.noMezclaCategoriasNiAdmiteBorradoresEnUnaSesion` |
| RN-02 Fases configurables | `EdicionRepositoryTest`, `PuntuacionServiceIT.enUnaFaseSinCribaPasanTodasYNoSePublicaNada` |
| RN-03 Plazo y correcciones | `AgrupacionServiceTest.fueraDePlazoElRepresentanteNoPuedeInscribirNiModificar`, `secretariaPuedeCorregirTrasElCierreSinIncumplirLosLimites` |
| RN-04 Peña opcional | `AgrupacionServiceTest.unRepresentanteSoloGestionaSusAgrupaciones` (solo la asocia Secretaría) |
| RN-05 Datos privados | El tipo `ComponentePublico` no contiene datos privados; `VistasIT` abre la ficha pública |
| RN-06 Límites de componentes | `AgrupacionServiceTest.enviarARevisionValidaLimitesModalidad` |
| RN-07 Participación múltiple | Sin prueba: el sistema no aplica ninguna restricción |
| RN-08 Sorteo | `SorteoServiceTest` |
| RN-09 Publicación de puntuaciones | `PuntuacionServiceIT` |
| RN-10 Archivo histórico | `ArchivoServiceIT`, `VistasIT.elPublicoBuscaEnElArchivoYAbreUnaFicha` |

## 5. Técnicas de diseño de casos

- **Valores límite:** las notas se prueban en 0, 50 y 100, y fuera de rango en -0,1 y 100,1; las contraseñas, con 9 y 73 caracteres.
- **Clases de equivalencia:** nombres de usuario vacíos, demasiado cortos, con espacios y con letras no admitidas.
- **Casos negativos de seguridad:** un representante intenta leer, modificar y enviar una agrupación ajena; Secretaría intenta gestionar cuentas; un visitante intenta catalogar; se intenta guardar un enlace `javascript:`.
- **Transiciones de estado:** una inscripción enviada no se puede reenviar ni modificar.

## 6. Pruebas de aceptación manuales

Realizadas por el equipo en el navegador, en local y con los datos de demostración:

| Recorrido | Resultado |
| :--- | :--- |
| El jurado puntúa, Secretaría cierra la fase y el público ve solo las eliminadas | Correcto |
| Tras el cierre, el jurado no puede cambiar notas y en la fase siguiente ve solo las clasificadas | Correcto |
| El Administrador crea una cuenta, el usuario cambia su contraseña y pierde el acceso al ser desactivado | Correcto |

## 7. Pendiente

- Medir la cobertura con JaCoCo; todavía no hay un dato que publicar.
- Probar el bloqueo optimista con dos modificaciones simultáneas.
- Ampliar las pruebas contra MySQL: las de reglas de negocio y vistas solo usan H2.
- Automatizar un recorrido completo en un navegador real.
