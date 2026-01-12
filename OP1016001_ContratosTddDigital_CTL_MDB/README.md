# 🚀 Azure DevOps Pipeline – Build y Despliegue Multi-Entorno 

Este pipeline de **Azure DevOps** gestiona la construcción y despliegue de aplicaciones usando **templates centralizados** y soporte **multi-entorno**. Template generico usado para que los equipos puedan customizar el YAML respetando lineamientos del area DevOps.

- **Trigger:** Se ejecuta automáticamente en las ramas `develop`, `release` y `master`.  
- **Exclusión:** Cambios en `/azure-pipelines.yml` no disparan el pipeline.  
- **Parámetro de pool (`agentPool`):** Valores posibles: `Empty`, `DeployWAS`, `DeployMonusinAP`, `DeployMonusinQA`, `DeployMonusinPROD`. Si se deja en `Empty`, se asigna automáticamente según la rama: `master` → `DeployMonusinPROD`, `release` → `DeployMonusinQA`, `develop` u otras → `DeployMonusinAP`.

- **Recursos:** Repositorio de templates compartidos: `Administración TI/NU1098009_PipelinesTemplates_DevOps` (rama `master`).  
- **Nombre de la Build:** `<nombre-rama>.<fecha><número-revisión>` (Ej: `develop.20250819.1`).

- **Stage: Build**
  - **Job:** Build
  - **Pool:** Determinado por parámetro `agentPool` o por rama si es `Empty`.
  - **Pasos:**
    1. `checkout` del repositorio con limpieza y fetch depth 1.
    2. Template `gradlew.yml`:
       - `appName`: `$(AppName)`
       - `gradlewOptions`: `--stacktrace --warning-mode all`
       - Archivos a copiar: carpeta `build/libs`

- **Resumen:** Pipeline multi-entorno con asignación automática de pools, uso de templates centralizados para consistencia, triggers en ramas clave y posibilidad de sobreescribir el pool de agente según necesidad.
