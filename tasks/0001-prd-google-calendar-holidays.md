# PRD – Librería Kotlin para Festivos Google Calendar

## Introducción / Resumen
Construir una librería Kotlin (enfocada a JVM) reutilizable por desarrolladores externos que permita consultar los calendarios públicos de Google Calendar y determinar si una fecha concreta es festiva. Cuando la fecha sea festiva, la librería debe devolver información contextual en inglés (nombre, descripción y país asociado). El objetivo principal es simplificar la integración con Google Calendar para proyectos que necesitan validar días hábiles o mostrar detalles de festivos sin reimplementar lógica ni flujos de credenciales.

## Objetivos
- Facilitar a cualquier desarrollador Kotlin (open source) la consulta confiable de festivos globales usando Google Calendar.
- Ofrecer una API coherente con Kotlin que soporte tanto llamadas sincrónicas como `suspend`.
- Proveer mecanismos de configuración de credenciales desde archivos o variables de entorno, evitando exposición de secretos en el código.
- Incluir capacidades de caché configurables y manejo robusto de errores para tolerar fallos temporales de la API externa.

## Historias de Usuario
- Como desarrollador backend, quiero invocar una función sencilla que me diga si una fecha específica es festiva y obtener su detalle, para validar reglas de negocio rápidamente.
- Como desarrollador que usa coroutines, necesito una versión `suspend` de la consulta de festivos para integrarla con mis flujos asincrónicos sin bloquear hilos.
- Como integrador que despliega en distintas regiones, quiero poder indicar diferentes calendarios públicos y caching persistente para minimizar llamadas repetidas y manejar cuotas.
- Como DevOps, deseo configurar las credenciales de Google Calendar mediante archivos seguros o variables de entorno, sin hardcodearlas en la aplicación.

## Requerimientos Funcionales
1. La librería debe exponer un método principal que reciba un identificador de calendario y una fecha (zona horaria configurable) y devuelva si es festivo.
2. El método debe ofrecer variantes sincrónica y `suspend`, manteniendo la misma firma lógica.
3. Cuando la fecha sea festiva, la respuesta debe incluir nombre oficial y descripción en inglés, junto con el país asociado al calendario consultado; no es necesario devolver el tipo de festivo.
4. La librería debe permitir consultar múltiples calendarios públicos de Google Calendar, incluyendo los listados por país que ofrece Google (p. ej. `en.usa#holiday@group.v.calendar.google.com`), sin requerir cambios de código.
5. Se debe proporcionar una estructura de configuración para definir credenciales (API key u OAuth), opciones de caché, zona horaria por defecto y comportamiento ante errores.
6. La carga de credenciales debe soportar lectura desde archivo (p. ej. JSON de servicio) y variables de entorno, documentando los formatos esperados.
7. Debe existir una capa de caché configurable que pueda operar en memoria o persistir en archivo local, con políticas de expiración parametrizables.
8. La librería debe exponer mecanismos de manejo de errores que diferencien fallos transitorios (reintentables) de errores definitivos (credenciales inválidas, calendario inexistente) e incluir mensajes claros.
9. Se debe ofrecer la capacidad de forzar una recarga (bypass) del caché para escenarios donde se requiera información fresca.
10. La librería debe ser empaquetada como artefacto publicable (p. ej. Maven/Gradle) y documentar su uso básico, incluyendo cómo realizar la consulta de un día concreto, con ejemplos en inglés.
11. La documentación de la librería debe incluir ejemplos explícitos para los calendarios públicos de España y Alemania.

## Non-Goals (Fuera de Alcance)
- No se construirá una interfaz gráfica ni componentes UI.
- No se gestionarán automatizaciones para descubrimiento dinámico de todos los calendarios disponibles; la selección dependerá del integrador.
- No se implementará manejo de autenticación avanzada (OAuth consent screen); se asumirá que la configuración de credenciales se realiza fuera de la librería.
- No se proveerán servicios de backend o APIs externas; el alcance es la librería Kotlin.

## Consideraciones de Diseño
- Diseñar la API de forma idiomática para Kotlin (data classes inmutables, coroutines, uso de `Result` o excepciones controladas) y documentar convenciones, asegurando que los ejemplos y textos estén en inglés.
- Exponer un punto de extensión para que el integrador pueda añadir transformadores de respuesta (p. ej. mapeo a modelos propios) sin duplicar lógica.
- Mantener dependencias mínimas y evitar frameworks pesados; priorizar librerías estándar, `kotlinx.coroutines` y cliente HTTP ligero.
- Incluir ejemplos de configuración Gradle/Maven y snippets de uso en la documentación.

## Consideraciones Técnicas
- Utilizar las APIs oficiales de Google Calendar (REST v3) con autenticación mediante API key o credenciales de servicio (OAuth 2.0) según las necesidades del integrador.
- Implementar cliente HTTP que permita configurar timeouts, backoff exponencial y reintentos en errores 5xx o de red.
- Normalizar fechas usando `java.time` (`LocalDate`, `ZoneId`) para evitar inconsistencias de zona horaria y garantizar que las cadenas relevantes se manejen en inglés (p. ej., seleccionando calendarios públicos con descripciones en ese idioma).
- Estructurar la caché con interfaz común e implementaciones concretas (memoria, archivo) para que el integrador pueda elegir o implementar la suya.
- Añadir telemetría/logging opcional que respete buenas prácticas (sin exponer secretos) y ayude al diagnóstico de errores.

## Métricas de Éxito
- Tiempo promedio de integración menor a una jornada para un desarrollador junior siguiendo la documentación.
- Al menos 90% de las consultas repetidas resueltas desde caché en entornos con calendarios conocidos, reduciendo la latencia media.
- Cobertura de tests unitarios >80% para lógica de consulta, normalización de datos y caché.
- Cero errores críticos reportados en las primeras integraciones piloto tras dos semanas de uso.

## Preguntas Abiertas
No hay preguntas abiertas adicionales; con las aclaraciones actuales el alcance queda cerrado.
