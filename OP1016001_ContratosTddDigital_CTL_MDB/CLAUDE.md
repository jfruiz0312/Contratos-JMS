# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Descripcion del Proyecto

Este es un **Message Driven Bean (MDB)** de Java EE que procesa mensajes de IBM MQ para generar, firmar digitalmente y almacenar documentos de Tarjetas de Debito Digital (TDD). El sistema genera PDFs con JasperReports, los firma digitalmente, los almacena en Content Manager (CM) y envia notificaciones via Latinia.

## Comandos de Build

```bash
# Construir el proyecto (genera el EAR)
./gradlew build

# Construir con informacion de depuracion
./gradlew build --stacktrace --warning-mode all

# Limpiar y construir
./gradlew clean build
```

El artefacto generado es `EscuchadorContratosTDDigitalMDBEAR.ear` ubicado en `EscuchadorContratosTDDigitalMDBEAR/build/libs/`.

## Arquitectura

### Estructura de Modulos

```
EscuchadorContratosTDDigitalMDB/     # Modulo EJB principal
  ejbModule/                         # Codigo fuente Java
  resources/                         # Configuraciones y log4j2

EscuchadorContratosTDDigitalMDBEAR/  # Empaquetado EAR
  EarContent/jaspers/                # Plantillas Jasper (.jasper, .jrxml)
```

### Flujo Principal

1. **EscuchadorBean.java** - MDB que recibe mensajes JMS de la cola IBM MQ
2. Segun el indicador del mensaje (`D`=Desbloqueo, `C`=Cancelacion, `R`=Renovacion, otro=Emision), se procesan los documentos correspondientes
3. **ProcesaServicio.java** - Orquesta la generacion de documentos:
   - Genera PDF base con JasperReports
   - Aplica marca de agua para copia cliente
   - Firma digitalmente el documento
   - Envia ORIGINAL y COPIA a Content Manager
4. **GenerarDocumento.java** - Genera PDFs y arma requests para CM
5. **ContentManagerService.java** - Comunicacion MQ con Content Manager
6. **EnviosLatinia.java** - Envio de notificaciones por correo

### Tipos de Documentos Procesados

| Indicador | Tipo | Documentos Generados |
|-----------|------|---------------------|
| (default) | Emision | Solicitud TDD, Contrato TDD, Terminos y Condiciones, Contrato Marco (opcional) |
| `D` | Desbloqueo | Carta Desbloqueo TDD |
| `C` | Cancelacion | Carta Cancelacion TDD |
| `R` | Renovacion | Carta Renovacion TDD |

### Codigos de Respuesta

- `000000` - Exito
- `900002` - No se genero documento
- `900008` - Fallo documento original en CM
- `900009` - Fallo documento copia en CM
- `900010` - Fallaron ambos documentos en CM

## Configuracion

El archivo `tddDigital-config.properties` contiene:
- Rutas locales para PDFs temporales (`/home/tddDigital/reportesLocales/`)
- Configuracion de colas MQ (host, manager, canal, puerto)
- URLs de servicios Latinia (adaptor, binary)
- Parametros del certificado para firma digital

**Ubicacion en runtime:** `/home/tddDigital/tddDigital-config.properties`

## Dependencias Clave

- **IBM MQ** - Mensajeria (com.ibm.mq.allclient:9.1.4.0)
- **JasperReports** - Generacion de PDFs (6.21.5)
- **iTextPDF/OpenPDF** - Manipulacion y firma de PDFs
- **Latinia** - Envio de notificaciones (libs propietarias)
- **Log4j2** - Logging

## CI/CD

El proyecto usa **Azure Pipelines** (`azure-pipelines.yml`) con diferentes configuraciones por ambiente:
- `develop` -> DESA
- `release` -> QA
- `master` -> PROD

Las variables de configuracion (IPs, puertos MQ, URLs) se inyectan desde grupos de variables de Azure DevOps.

## Clases de Soporte (Thread-Safe)

El proyecto incluye clases de soporte para garantizar Thread Safety en procesamiento concurrente:

### DocumentContext
`com.ba.escuchador.mdb.context.DocumentContext`

Encapsula todos los datos de una transaccion de documentos TDD. Resuelve el problema de Thread Safety al mantener datos por instancia en lugar de variables estaticas compartidas.

```java
// Uso recomendado
DocumentContext ctx = new DocumentContext();
ctx.setCartaSolicitud(pdfBytes);
ctx.setCorreoCliente("email@example.com");
GenerarDocumento.enviarLatiniaV2(ctx);
```

### LatiniaConnectionManager
`com.ba.escuchador.mdb.connection.LatiniaConnectionManager`

Singleton para gestionar conexiones a servicios Latinia. Reutiliza conexiones y maneja reconexion automatica.

```java
// Las conexiones se reutilizan automaticamente
LatiniaConnectionManager manager = LatiniaConnectionManager.getInstance();
manager.uploadPdfToBinaryStore(pdfBytes, "522");
manager.sendMessage(xmlMessage);
```

### ProcessingState (ProcesaServicio)
`ProcesaServicio.ProcessingState`

Clase interna que mantiene el estado de procesamiento de forma thread-safe, reemplazando variables estaticas.

## Metodos Legacy vs V2

| Metodo Legacy | Metodo Thread-Safe | Notas |
|---------------|-------------------|-------|
| `GenerarDocumento.enviarLatinia(Map)` | `GenerarDocumento.enviarLatiniaV2(DocumentContext)` | El legacy convierte internamente a V2 |
| `EscuchadorBean.enviarCorreo()` | Usa `crearDocumentContext()` internamente | Ya actualizado para usar DocumentContext |

## Trabajo Pendiente (TODO)

Las siguientes variables estaticas en `EscuchadorBean` aun necesitan refactorizarse a variables locales:
- `documentoParams`, `docLatinia`, `parametros`, `contratoParams`, `erroresMQ`

Actualmente se limpian con `clear()` al inicio de `onMessage()`, pero representan un riesgo menor de concurrencia.

## Notas Importantes

- El MDB permite hasta 3 reintentos por transaccion
- Los archivos temporales se generan en `/home/tddDigital/reportesLocales/` y se eliminan despues del procesamiento
- El certificado para firma digital esta en `jaspers/mlopez2.p12`
- Los Jaspers compilados (.jasper) y fuentes (.jrxml) estan en `EscuchadorContratosTDDigitalMDBEAR/EarContent/jaspers/`
- **IMPORTANTE**: Usar las versiones V2/Thread-Safe de los metodos para nuevo codigo
