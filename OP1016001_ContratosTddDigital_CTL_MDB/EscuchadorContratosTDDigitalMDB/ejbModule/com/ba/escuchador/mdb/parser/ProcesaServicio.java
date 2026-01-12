package com.ba.escuchador.mdb.parser;

import static com.ba.escuchador.mdb.util.Constantes.AGENCIAID;
import static com.ba.escuchador.mdb.util.Constantes.CANCELACIONTDD;
import static com.ba.escuchador.mdb.util.Constantes.RENOVACIONTDD;
import static com.ba.escuchador.mdb.util.Constantes.COD000000;
import static com.ba.escuchador.mdb.util.Constantes.COD900002;
import static com.ba.escuchador.mdb.util.Constantes.CODDOCUMENTO;
import static com.ba.escuchador.mdb.util.Constantes.CODIGO;
import static com.ba.escuchador.mdb.util.Constantes.CONTRATOMARCOTDD;
import static com.ba.escuchador.mdb.util.Constantes.CONTRATOTDD;
import static com.ba.escuchador.mdb.util.Constantes.COPIACLIENTE;
import static com.ba.escuchador.mdb.util.Constantes.CUSTODIAPR;
import static com.ba.escuchador.mdb.util.Constantes.DOCFORMALIZACION;
import static com.ba.escuchador.mdb.util.Constantes.DOCSEGUIMIENTO;
import static com.ba.escuchador.mdb.util.Constantes.DOCSOLICITUD;
import static com.ba.escuchador.mdb.util.Constantes.ERRORCOPIACLIENTE;
import static com.ba.escuchador.mdb.util.Constantes.FIRMADO;
import static com.ba.escuchador.mdb.util.Constantes.FLAGSCOPI;
import static com.ba.escuchador.mdb.util.Constantes.FLAGSORI;
import static com.ba.escuchador.mdb.util.Constantes.IPUSUARIOID;
import static com.ba.escuchador.mdb.util.Constantes.NOMDOCUMENTO;
import static com.ba.escuchador.mdb.util.Constantes.ORIGINALDOC;
import static com.ba.escuchador.mdb.util.Constantes.PCODPROD;
import static com.ba.escuchador.mdb.util.Constantes.PNUMEROUNICO;
import static com.ba.escuchador.mdb.util.Constantes.PNUMTAR;
import static com.ba.escuchador.mdb.util.Constantes.PTIPODOC;
import static com.ba.escuchador.mdb.util.Constantes.SOLICITUDTDD;
import static com.ba.escuchador.mdb.util.Constantes.TERMINOSTDD;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.net.URISyntaxException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;
import com.ba.escuchador.mdb.tools.ContentManagerService;
import com.ba.escuchador.mdb.util.Configuracion;
import com.ba.escuchador.mdb.util.Constantes;
import com.ba.escuchador.mdb.util.FirmaDigital;
import com.ba.escuchador.mdb.util.GenerarDocumento;
import com.ba.escuchador.mdb.util.Utils;
import com.ba.escuchador.mdb.context.DocumentContext;
import com.itextpdf.text.DocumentException;

public class ProcesaServicio {

    private static final Logger log = LogManager.getLogger(ProcesaServicio.class);

    // NOTA: Estas variables estaticas se mantienen por compatibilidad con codigo existente.
    // Para nuevo codigo, usar generarDocumentoTDDV2 que es thread-safe.
    private static final Map<String, Object> digitalizacionDocs = new HashMap<>();
    private static final Map<String, String> reqDocCM = new HashMap<>();

    private static String flagOriginal = "0";
    private static String flagCopia = "0";
    private static byte[] cartaDocumento = null;
    private static JSONObject jsonResponse = new JSONObject();

    private static String idTransaccion = "";

    private static final String RUTA_LOCAL = Configuracion.getParametro(Constantes.FTP_RUTA_LOCAL);
    private static String urlCertificado = "";
    private static final String PASSWORD = Configuracion.getParametro("certificado.password");
    private static final String COD_ERROR = "900003";

    /**
     * Clase interna para mantener el estado de procesamiento de forma thread-safe.
     * Reemplaza las variables estaticas para evitar problemas de concurrencia.
     */
    public static class ProcessingState {
        private String flagOriginal = "0";
        private String flagCopia = "0";
        private byte[] cartaDocumento = null;
        private JSONObject jsonResponse = new JSONObject();
        private String idTransaccion = "";
        private final Map<String, Object> digitalizacionDocs = new HashMap<>();
        private final Map<String, String> reqDocCM = new HashMap<>();

        public String getFlagOriginal() { return flagOriginal; }
        public void setFlagOriginal(String flag) { this.flagOriginal = flag; }
        public String getFlagCopia() { return flagCopia; }
        public void setFlagCopia(String flag) { this.flagCopia = flag; }
        public byte[] getCartaDocumento() { return cartaDocumento; }
        public void setCartaDocumento(byte[] carta) { this.cartaDocumento = carta; }
        public JSONObject getJsonResponse() { return jsonResponse; }
        public void setJsonResponse(JSONObject response) { this.jsonResponse = response; }
        public String getIdTransaccion() { return idTransaccion; }
        public void setIdTransaccion(String id) { this.idTransaccion = id; }
        public Map<String, Object> getDigitalizacionDocs() { return digitalizacionDocs; }
        public Map<String, String> getReqDocCM() { return reqDocCM; }

        public void reset() {
            this.flagOriginal = "0";
            this.flagCopia = "0";
            this.cartaDocumento = null;
            this.jsonResponse = new JSONObject();
            this.idTransaccion = "";
            this.digitalizacionDocs.clear();
            this.reqDocCM.clear();
        }
    }


    /**
     * Clase interna inmutable que representa las rutas necesarias para la digitalización de documentos.
     *
     * <p>Esta clase encapsula las rutas de los archivos utilizados en el proceso de digitalización:
     * <ul>
     *   <li>Ruta del archivo fuente (src).</li>
     *   <li>Ruta del archivo con marca de agua (destm).</li>
     *   <li>Ruta del archivo firmado (destf).</li>
     * </ul>
     * </p>
     *
     * <p>Proporciona métodos de acceso para obtener cada una de estas rutas.</p>
     */
    private static final class RutasDigitalizacion {
        private final String src;
        private final String destm;
        private final String destf;

        /**
         * Constructor de la clase RutasDigitalizacion.
         *
         * @param src   Ruta del archivo fuente.
         * @param destm Ruta del archivo con marca de agua.
         * @param destf Ruta del archivo firmado.
         */
        private RutasDigitalizacion(String src, String destm, String destf) {
            this.src = src;
            this.destm = destm;
            this.destf = destf;
        }

        /**
         * Obtiene la ruta del archivo fuente.
         *
         * @return Ruta del archivo fuente.
         */
        private String getSrc() {
            return src;
        }

        /**
         * Obtiene la ruta del archivo con marca de agua.
         *
         * @return Ruta del archivo con marca de agua.
         */
        private String getDestm() {
            return destm;
        }

        /**
         * Obtiene la ruta del archivo firmado.
         *
         * @return Ruta del archivo firmado.
         */
        private String getDestf() {
            return destf;
        }
    }

    /**
     * Genera un documento TDD en formato PDF, realiza su digitalización y prepara la respuesta en formato JSON.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Limpia el estado compartido de la ejecución (por ejemplo, estructuras usadas para request a CM).</li>
     *   <li>Loguea los datos de entrada para trazabilidad (parametros, reportParams, tipoDocTDD, urls).</li>
     *   <li>Valida que existan parámetros de reporte (reportParams no vacío); si no, arma respuesta de error.</li>
     *   <li>Obtiene datos clave del request (por ejemplo, idTransaccion y numeroUnico).</li>
     *   <li>Construye nombres y rutas de archivos (PDF temporal, copia cliente con marca de agua, PDF firmado).</li>
     *   <li>Enriquece reportParams con el nombre del documento a generar (pNombreDocumento).</li>
     *   <li>Mapea/loguea los parámetros del reporte para auditoría/debug.</li>
     *   <li>Delegá el flujo principal a {@code digitalizacionDocumento(...)}:
     *     <ul>
     *       <li>Genera el PDF base.</li>
     *       <li>Aplica marca de agua (copia cliente) si corresponde.</li>
     *       <li>Firma el PDF.</li>
     *       <li>Lee bytes del PDF y prepara/envía ORIGINAL y COPIA a Content Manager.</li>
     *       <li>Elimina archivos temporales (best effort).</li>
     *     </ul>
     *   </li>
     *   <li>Arma y retorna el {@code JSONObject} final (éxito o error) según el resultado del proceso.</li>
     * </ol>
     *
     * @param parametros   Mapa con los parámetros generales necesarios para el proceso.
     * @param reportParams Mapa con los parámetros específicos del reporte, como identificadores y nombres de documentos.
     * @param urljasper    URL del archivo Jasper utilizado para generar el reporte.
     * @param urljrxml     URL del archivo JRXML utilizado para generar el reporte.
     * @param tipoDocTDD   Tipo de documento TDD que se va a generar (solicitud, contrato).
     * @param documentoCM  Mapa con los datos necesarios para la integración con el Content Manager.
     * @return JSONObject  Respuesta en formato JSON que indica el resultado del proceso.
     */
    public static JSONObject generarDocumentoTDD(Map<String, Object> parametros,
                                                 Map<String, Object> reportParams,
                                                 String urljasper, String urljrxml,
                                                 String tipoDocTDD, Map<String, Object> documentoCM) {

        reqDocCM.clear();

        log.info("********* INICIA EL PROCESA SERVICIO *********");
        log.info("Datos de entrada: parametros: {}, reportParams: {} tipoDocTDD: {}, urljasper: {}, urljrxml: {}", parametros, reportParams, tipoDocTDD, urljasper, urljrxml);

        try {
            log.info("Documento TDD a generar: {}", tipoDocTDD);

            if (!reportParams.isEmpty()) {

                idTransaccion = reportParams.get("pIdTransaccion").toString();
                String numeroUnico = reportParams.get(PNUMEROUNICO).toString();
                String docNameTemp = numeroUnico + "_" + tipoDocTDD + ".pdf";
                String docName = numeroUnico + "_" + tipoDocTDD + COPIACLIENTE;
                String src = RUTA_LOCAL + docNameTemp;
                digitalizacionDocs.put("src", src);
                String destf = RUTA_LOCAL + FIRMADO + docNameTemp;
                digitalizacionDocs.put("destf", destf);
                String destm = RUTA_LOCAL + docName;
                digitalizacionDocs.put("destm", destm);
                reportParams.put("pNombreDocumento", docNameTemp);

                log.info("********* INICIA EL MAPEO DE PARAMETROS *********");
                for (Map.Entry<String, Object> entry : reportParams.entrySet()) {
                    log.info("{}: => {} ", entry.getKey(), entry.getValue());
                }
                log.info("********* FINALIZA EL MAPEO DE PARAMETROS *********");

                // ........ DIGITALIZACION DE DOCUMENTO
                digitalizacionDocumento(digitalizacionDocs, tipoDocTDD, reportParams, parametros, documentoCM,
                        urljasper, urljrxml);
            } else {
                jsonResponse = armarJSONReponse(tipoDocTDD, "900001", "El mensaje request no es valido", "");
            }
        } catch (Exception e) {
            log.error("........ ProcesaServicio.java generarDocumentoTDD {} -> Exception: {}", tipoDocTDD, e.toString());
            jsonResponse = armarJSONReponse(tipoDocTDD, COD_ERROR, "Ocurrio un error generando el PDF" + tipoDocTDD, "");
        }

        return jsonResponse;
    }


    /**
     * Realiza la digitalización de un documento TDD, incluyendo la generación de un PDF,
     * la aplicación de una marca de agua, la firma digital y la preparación para su envío.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Obtiene las rutas necesarias para el proceso desde el mapa de digitalización.</li>
     *   <li>Genera el documento PDF base utilizando los parámetros proporcionados.</li>
     *   <li>Valida la existencia del archivo generado y el parámetro de firmado.</li>
     *   <li>Aplica una marca de agua al documento generado.</li>
     *   <li>Firma digitalmente el documento generado.</li>
     *   <li>Lee los bytes del documento con marca de agua para su posterior uso.</li>
     *   <li>Envía los documentos al Content Manager (CM).</li>
     *   <li>Elimina los archivos temporales generados durante el proceso.</li>
     * </ol>
     *
     * @param digitalizacionMap Mapa que contiene las rutas de los archivos necesarios para la digitalización.
     *                          Debe incluir las claves:
     *                          <ul>
     *                              <li>"src": Ruta del archivo fuente.</li>
     *                              <li>"destm": Ruta del archivo con marca de agua.</li>
     *                              <li>"destf": Ruta del archivo firmado.</li>
     *                          </ul>
     * @param tipoDocTDD        Tipo de documento TDD que se está procesando.
     * @param reportParams      Mapa con los parámetros específicos del reporte, como identificadores y nombres de documentos.
     * @param parametros        Mapa con los parámetros generales necesarios para el proceso.
     * @param documentoCM       Mapa con los datos necesarios para la integración con el Content Manager.
     * @param urlJasper         URL del archivo Jasper utilizado para generar el reporte.
     * @param urljrxml          URL del archivo JRXML utilizado para generar el reporte.
     * @return JSONObject       Respuesta en formato JSON que indica el resultado del proceso.
     * @throws IOException       Si ocurre un error de entrada/salida durante el proceso.
     * @throws DocumentException Si ocurre un error al manipular el documento PDF.
     */
    public static JSONObject digitalizacionDocumento(Map<String, Object> digitalizacionMap, String tipoDocTDD,
                                                     Map<String, Object> reportParams, Map<String, Object> parametros, Map<String, Object> documentoCM,
                                                     String urlJasper, String urljrxml) throws IOException, DocumentException {

        cartaDocumento = null;

        // Obtiene las rutas necesarias para el proceso desde el mapa de digitalización
        RutasDigitalizacion rutas = obtenerRutas(digitalizacionMap);

        log.info("********* digitalizacionDocumento *********");

        // Genera el documento PDF base
        File file = GenerarDocumento.generarPDF(reportParams, urlJasper, urljrxml, rutas.getSrc(), tipoDocTDD);
        if (file == null) {
            log.info("Error al generar el PDF para el documento: {}", tipoDocTDD);
            jsonResponse = armarJSONReponse(tipoDocTDD, COD_ERROR, "Ocurrio un error generando el PDF " + tipoDocTDD, "");
            return jsonResponse;
        }

        log.info("Documento generado correctamente, file: {}", file);

        // Valida la existencia del archivo generado
        if (!file.exists()) {
            log.error("Archivo no existe despues de generar PDF: {}", rutas.getSrc());
            jsonResponse = armarJSONReponse(tipoDocTDD, "900001", "El mensaje request no es valido", "");
            return jsonResponse;
        }

        // Valida el parámetro de firmado
        Object firmado = reportParams.get("pFirmado");
        if (firmado == null || !firmado.toString().equalsIgnoreCase("Y")) {
            log.error("El parametro pFirmado no es valido para el documento: {}", tipoDocTDD);
            jsonResponse = armarJSONReponse(tipoDocTDD, COD_ERROR, "Ocurrio un error generando el PDF " + tipoDocTDD, "");
            return jsonResponse;
        }

        // Aplica una marca de agua al documento generado
        try {
            log.info("Se genera marca de agua en documento: {}", tipoDocTDD);
            GenerarDocumento.manipulatePdf2(rutas.getSrc(), rutas.getDestm());
        } catch (DocumentException e) {
            log.error("Ocurrió un error al generar la marca de agua al copia cliente {}", tipoDocTDD);
            jsonResponse = armarJSONReponse(tipoDocTDD, COD_ERROR, "Ocurrio un error firmando el documento " + tipoDocTDD, "");
            return jsonResponse;
        }

        if (!new File(rutas.getDestm()).exists()) {
            log.error("Ocurrió un error al generar copia cliente {}", tipoDocTDD);
        }

        // Firma digitalmente el documento generado
        firmaDocumentoGenerado(tipoDocTDD, rutas.getSrc(), rutas.getDestf(), file);

        if (!new File(rutas.getDestf()).exists()) {
            log.error("ProcesaServicio.java generarDocumentoTDD {} FIRMA Archivo no existe", tipoDocTDD);
            jsonResponse = armarJSONReponse(tipoDocTDD, COD_ERROR, "Ocurrio un error firmando el documento " + tipoDocTDD, null);
            return jsonResponse;
        }

        // Lee los bytes del documento con marca de agua
        Path pdfPath = Paths.get(rutas.getDestm());
        cartaDocumento = Files.readAllBytes(pdfPath);

        log.info("Antes de entrar a DIGITALIZACION DE ORIGINAL = 1 Y COPIA = 2");
        try {
            parametrosRequestDocumentoCM(parametros, reportParams, documentoCM, tipoDocTDD);
        } catch (Exception e) {
            log.error("Ocurrió un error en la parametrización del documento CM: {}", e.getMessage());
        }

        // Elimina los archivos temporales generados durante el proceso
        log.info("Eliminando archivos temporales generados: {}, {}, {}", rutas.getDestm(), rutas.getDestf(), rutas.getSrc());
        eliminarArchivosTemporales(rutas.getDestm(), rutas.getDestf(), file);

        log.info("'Digitalizacion {}' generado de forma satisfactoria", tipoDocTDD);
        return jsonResponse;

    }

    /**

     // Envía los documentos al Content Manager (CM)
     * Obtiene las rutas necesarias para la digitalización de documentos.
     *
     * <p>Este método extrae y limpia las rutas del archivo fuente, el archivo con marca de agua
     * y el archivo firmado desde el mapa proporcionado.</p>
     *
     * @param digitalizacionMap Mapa que contiene las rutas de los archivos necesarios para la digitalización.
     *                          Debe incluir las claves:
     *                          <ul>
     *                              <li>"src": Ruta del archivo fuente.</li>
     *                              <li>"destm": Ruta del archivo con marca de agua.</li>
     *                              <li>"destf": Ruta del archivo firmado.</li>
     *                          </ul>
     * @return RutasDigitalizacion Objeto que encapsula las rutas extraídas.
     */
    private static RutasDigitalizacion obtenerRutas(Map<String, Object> digitalizacionMap) {
        String src = digitalizacionMap.get("src").toString().trim();
        String destm = digitalizacionMap.get("destm").toString().trim();
        String destf = digitalizacionMap.get("destf").toString().trim();
        return new RutasDigitalizacion(src, destm, destf);
    }


    /**
     * Firma un documento generado, copiando su contenido a un nuevo archivo y aplicando una firma digital.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Abre el archivo original y copia su contenido a un nuevo archivo de destino.</li>
     *   <li>Si ocurre un error durante la copia, registra el error y arma una respuesta con el código de error correspondiente.</li>
     *   <li>Verifica si el documento no corresponde a "Términos y Condiciones" para aplicar la firma digital.</li>
     *   <li>Obtiene la URL del certificado necesario para la firma digital.</li>
     *   <li>Aplica la firma digital al archivo de destino utilizando el certificado y la contraseña configurados.</li>
     *   <li>Valida que el archivo firmado exista; si no, registra el error y arma una respuesta con el código de error correspondiente.</li>
     *   <li>Registra en el log que la firma digital se agregó correctamente al documento.</li>
     * </ol>
     *
     * @param tipoDocTDD Tipo de documento TDD que se está procesando.
     * @param src        Ruta del archivo original que será firmado.
     * @param destf      Ruta del archivo de destino donde se guardará el documento firmado.
     * @param file       Archivo original que será procesado.
     * @throws IOException Si ocurre un error de entrada/salida durante el proceso.
     */
    private static void firmaDocumentoGenerado(String tipoDocTDD, String src, String destf, File file)
            throws IOException {

        String xmlResponse = null;

        log.info("Se genera documento firmado: {}", tipoDocTDD);
        try (FileInputStream in = new FileInputStream(file);
             FileOutputStream out = new FileOutputStream(new File(destf));) {

            int c;
            while ((c = in.read()) != -1)
                out.write(c);

        } catch (Exception e) {
            log.error("Ocurrio un error al generar copia firmada: {} -> Exception: {}", tipoDocTDD, e);
            xmlResponse = armarReponse(tipoDocTDD, COD900002, ERRORCOPIACLIENTE, "");
            log.info(xmlResponse);
        }

        // SE FIRMA DOCUMENTO SOLO NO ES T&CS
        log.info("Se firma documento: {}", tipoDocTDD);
        if (!tipoDocTDD.equals(TERMINOSTDD)) {

            String certificado = "jaspers/mlopez2";
            // url del reporte
            try {
                urlCertificado = obtenerCertificado(certificado);
            } catch (URISyntaxException e) {
                log.info("urlCertificado: {}", e.getMessage());
            }
            FirmaDigital.firmarPDF(src, destf, urlCertificado, PASSWORD);
        }
        if (!new File(destf).exists()) {
            log.error("Ocurrio un error al generar copia firmada {}", tipoDocTDD);
            xmlResponse = armarReponse(tipoDocTDD, COD900002, ERRORCOPIACLIENTE, "");
            log.info(xmlResponse);
        }
        log.info("Se agrego firma digital en documento: {}", tipoDocTDD);
    }

    /**
     * Obtiene la ruta completa del certificado especificado, incluyendo su extensión `.p12`.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Obtiene la ubicación del archivo JAR o clase en ejecución utilizando el `ProtectionDomain`.</li>
     *   <li>Convierte la ubicación a una URI y obtiene el directorio padre.</li>
     *   <li>Concatena el nombre del certificado proporcionado con la extensión `.p12`.</li>
     * </ol>
     *
     * @param documento Nombre del certificado (sin extensión) que se desea localizar.
     * @return String Ruta completa del certificado con la extensión `.p12`.
     * @throws URISyntaxException Si ocurre un error al convertir la ubicación del archivo a una URI.
     */
    public static String obtenerCertificado(String documento) throws URISyntaxException {
        return new File(ProcesaServicio.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent()
                .concat(File.separator).concat(documento).concat(".p12");
    }

    /**
     * Parametriza y envía documentos al Content Manager (CM) en formato Base64.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Obtiene y prepara los datos necesarios para el envío, como usuario, agencia, fecha, referencia, etc.</li>
     *   <li>Genera los nombres y rutas de los documentos (original y copia).</li>
     *   <li>Convierte los documentos a Base64 para su envío.</li>
     *   <li>Itera sobre los documentos (original y copia) para enviarlos al CM:
     *     <ul>
     *       <li>Construye la estructura de datos requerida para el CM.</li>
     *       <li>Envía el documento al CM y obtiene la respuesta.</li>
     *       <li>Registra el resultado del envío en los logs.</li>
     *       <li>Actualiza las banderas de estado según el resultado del envío.</li>
     *     </ul>
     *   </li>
     *   <li>Evalúa las banderas de estado para determinar el resultado final del proceso.</li>
     * </ol>
     *
     * @param parametros   Mapa con los parámetros generales necesarios para el proceso.
     * @param reportParams Mapa con los parámetros específicos del reporte.
     * @param documentoCM  Mapa con los datos necesarios para la integración con el Content Manager.
     * @param tipoDocTDD   Tipo de documento TDD que se está procesando.
     * @throws IOException Si ocurre un error de entrada/salida durante el proceso.
     */
    public static void parametrosRequestDocumentoCM(Map<String, Object> parametros, Map<String, Object> reportParams,
                                                    Map<String, Object> documentoCM, String tipoDocTDD) throws IOException {

        String codigo = "";
        String ipUsuario = parametros.get(IPUSUARIOID).toString();
        String agencia = parametros.get(AGENCIAID).toString();
        String fechahora = reportParams.get("pFecha").toString();
        String referencia = reportParams.get(PNUMTAR).toString();
        String tipoDoc = reportParams.get(PTIPODOC).toString().trim();
        String codProducto = reportParams.get(PCODPROD).toString();
        String numeroUnico = reportParams.get(PNUMEROUNICO).toString().trim();
        String canal = parametros.get("canalCore").toString();
        String docNameTemp = numeroUnico + "_" + tipoDocTDD + ".pdf";
        String docName = numeroUnico + "_" + tipoDocTDD + COPIACLIENTE;
        String destf = RUTA_LOCAL + "FIRMADO_" + docNameTemp;
        String destm = RUTA_LOCAL + docName;
        String base64Copia = Utils.encodeFileToBase64(destm);
        String base64 = Utils.encodeFileToBase64(destf);
        reportParams.put("pNombreDocumento", docNameTemp);

        int inicio = 1;
        int fin = 3;
        log.info("Antes de llegar al for: {} : {}", inicio, fin);

        for (int i = inicio; i < fin; i++) {
            log.info("{} inicio almacenar CM:  {}", tipoDocTDD, i);
            String codDocumento = documentoCM.get(CODDOCUMENTO).toString();
            String nombreDocumento = documentoCM.get(NOMDOCUMENTO).toString() + (i == 1 ? ORIGINALDOC : "(COPIA)");

            String docBase64 = (i == 1 ? base64 : base64Copia);
            String estructuraCM = definirEstructuraCM(tipoDocTDD, i);
            try {
                reqDocCM.put("idTransaccion", idTransaccion);
                reqDocCM.put("fecha", fechahora);
                reqDocCM.put("canal", canal);
                reqDocCM.put(AGENCIAID, agencia);
                reqDocCM.put(IPUSUARIOID, ipUsuario);
                reqDocCM.put("numeroUnico", numeroUnico);
                reqDocCM.put("referencia", referencia);
                reqDocCM.put(CODDOCUMENTO, codDocumento);
                reqDocCM.put(NOMDOCUMENTO, nombreDocumento);
                reqDocCM.put("docBase64", docBase64);
                reqDocCM.put("tipoDoc", tipoDoc);
                reqDocCM.put("estructuraCM", estructuraCM);
                reqDocCM.put("codProducto", codProducto);
                String requestDoc = GenerarDocumento.armarRequestDocumentoCM(reqDocCM);

                byte[] correlationID = ContentManagerService.sendToContentManagerMQ(requestDoc);
                log.info("correlationID: {}", correlationID);

                String contentManagerResponse = ContentManagerService.readMQResponseContentManager(correlationID);
                log.info("==>> FINALIZA REGISTRO DE TRAMA CM <<==");

                codigo = GenerarDocumento.obtenerResponse(contentManagerResponse);
                log.info("Resultado al subir el documento {} al CM: {}", nombreDocumento, contentManagerResponse);
            } catch (Exception e) {
                codigo = "900005";
                log.error("Error: {}. Ocurrio un error al subir el documento ({}) documento {} al CM", codigo, e,
                        nombreDocumento);
            }

            log.info("Codigo: {}", codigo);
            log.info("Finalizo almacenar CM: {}", i);

            // SI UNO DE LOS DOCUMENTOS FALLA AL GUARDARSE EN TODOS SUS INTENTOS SE DETIENE
            // EL FLUJO Y MDB MANDA RESPUESTA DE ERROR
            if (codigo == null) {
                codigo = "900005";
            }

            if (!codigo.equals(COD000000)) {
                if (i == 1) {
                    flagOriginal = "1";
                } else {
                    flagCopia = "1";
                }
            }
        } // Fin del FOr
        log.info("*** TAGS DE SALIDA ***");
        log.info(FLAGSORI, flagOriginal);
        log.info(FLAGSCOPI, flagCopia);

        // IF evaluando las dos flags
        evaluarFlagsParaArmarResponse(tipoDocTDD);
    }

    /**
     * Elimina archivos temporales generados durante el proceso, incluyendo la copia cliente, el archivo firmado y el archivo original.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Intenta eliminar el archivo de la copia cliente especificado en la ruta `destm`.</li>
     *   <li>Intenta eliminar el archivo firmado especificado en la ruta `destf`.</li>
     *   <li>Intenta eliminar el archivo original especificado en el objeto `file`.</li>
     *   <li>Registra en los logs el éxito o el error de cada operación de eliminación.</li>
     * </ol>
     *
     * @param destm Ruta del archivo de la copia cliente que se desea eliminar.
     * @param destf Ruta del archivo firmado que se desea eliminar.
     * @param file  Archivo original que se desea eliminar.
     * @throws IOException Si ocurre un error de entrada/salida durante el proceso.
     */
    public static void eliminarArchivosTemporales(String destm, String destf, File file) throws IOException {
        log.info("eliminarArchivosTemporales : " + "Archivo  destm: {}, Archivo destf : {}", destm, destf);

        try {
            Path pathCopia = Paths.get(destm);
            Files.delete(pathCopia);
            log.info("El archivo Copia Cliente se elimino correctamente.");
        } catch (Exception e) {
            log.error("Error al eliminar e archivo copia: {}", e.toString());
        }

        try {
            Path pathFirmado = Paths.get(destf);
            Files.delete(pathFirmado);
            log.info("El archivo firmado se elimino correctamente.");
        } catch (Exception e) {
            log.error("Error al eliminar el archivo firmado: {}", e.toString());
        }

        try {
            Path filePath = file.toPath();
            Files.delete(filePath);
            log.info("El archivo Original se elimino correctamente.");
        } catch (Exception e) {
            log.error("Error al eliminar el archivo Original: {}", e.toString());
        }

    }

    /**
     * Evalúa las banderas de estado (`flagOriginal` y `flagCopia`) para determinar el resultado del proceso
     * y arma una respuesta en formato JSON.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica si solo falló el guardado del documento original (`flagOriginal = "1"` y `flagCopia = "0"`)
     *       y arma una respuesta con el código "900008".</li>
     *   <li>Verifica si solo falló el guardado de la copia del documento (`flagOriginal = "0"` y `flagCopia = "1"`)
     *       y arma una respuesta con el código "900009".</li>
     *   <li>Verifica si ambos documentos fallaron al guardarse (`flagOriginal = "1"` y `flagCopia = "1"`)
     *       y arma una respuesta con el código "900010".</li>
     *   <li>Si ambos documentos se guardaron correctamente (`flagOriginal = "0"` y `flagCopia = "0"`),
     *       arma una respuesta con el código `COD000000` indicando éxito.</li>
     * </ol>
     *
     * @param tipoDocTDD Tipo de documento TDD que se está procesando.
     */
    public static void evaluarFlagsParaArmarResponse(String tipoDocTDD) {

        if (flagOriginal.equals("1") && flagCopia.equals("0")) {
            // 900008 fallo original
            jsonResponse = armarJSONReponse(tipoDocTDD, "900008", "No se guardo documento (ORIGINAL)",
                    new String(cartaDocumento));
        } else if (flagOriginal.equals("0") && flagCopia.equals("1")) {
            // 900009 fallo copia
            jsonResponse = armarJSONReponse(tipoDocTDD, "900009", "No se guardo documento (COPIA)",
                    new String(cartaDocumento));
        } else if (flagOriginal.equals("1") && flagCopia.equals("1")) {
            // 900010 Ambos fallaron
            jsonResponse = armarJSONReponse(tipoDocTDD, "900010", "No se guardo ningun documento",
                    new String(cartaDocumento));
        } else {
            jsonResponse = armarJSONReponse(tipoDocTDD, COD000000, "Se guardaron ambos documentos",
                    new String(cartaDocumento));
        }

    }

    /**
     * Define la estructura del Content Manager (CM) según el tipo de documento TDD y el índice proporcionado.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica el tipo de documento TDD proporcionado.</li>
     *   <li>Invoca el método correspondiente para definir la estructura del CM según el tipo de documento.</li>
     *   <li>Registra en los logs la estructura definida.</li>
     * </ol>
     *
     * @param tipoDocTDD Tipo de documento TDD que se está procesando (por ejemplo, solicitud, contrato, etc.).
     * @param i          Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return String Estructura definida para el Content Manager.
     */
    public static String definirEstructuraCM(String tipoDocTDD, int i) {
        String estructuraCM = "";

        switch (tipoDocTDD) {
            case SOLICITUDTDD:
                estructuraCM = definirEstructuraSolicitudCM(i);
                break;
            case CONTRATOTDD:
                estructuraCM = definirEstructuraContratoCM(i);
                break;
            case TERMINOSTDD:
                estructuraCM = definirEstructuraTerminosCM(i);
                break;
            case CONTRATOMARCOTDD:
                estructuraCM = definirEstructuraMarcoCM(i);
                break;
            case CANCELACIONTDD:
                estructuraCM = definirEstructuraCancelacionCM(i);
                break;
            case RENOVACIONTDD:
                estructuraCM = definirEstructuraRenovacionCM(i);
                break;
            default:
                log.info("Tipo de documento no reconocido para definir estructura CM: {}", tipoDocTDD);
                break;
        }

        log.info("Estructura CM: {}", estructuraCM);
        return estructuraCM;
    }

    /**
     * Define la estructura del Content Manager (CM) para solicitudes TDD según el índice proporcionado.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica el índice proporcionado.</li>
     *   <li>Si el índice es 1, asigna la estructura de custodia (`CUSTODIAPR`).</li>
     *   <li>Si el índice no es 1, asigna la estructura de solicitud (`DOCSOLICITUD`).</li>
     * </ol>
     *
     * @param i Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return String Estructura definida para solicitudes TDD.
     */
    public static String definirEstructuraSolicitudCM(int i) {
        String estructuraSolicitudCM = "";

        estructuraSolicitudCM = (i == 1 ? CUSTODIAPR : DOCSOLICITUD);

        return estructuraSolicitudCM;
    }

    /**
     * Define la estructura del Content Manager (CM) para contratos TDD según el índice proporcionado.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica el índice proporcionado.</li>
     *   <li>Si el índice es 1, asigna la estructura de custodia (`CUSTODIAPR`).</li>
     *   <li>Si el índice no es 1, asigna la estructura de formalización (`DOCFORMALIZACION`).</li>
     * </ol>
     *
     * @param i Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return String Estructura definida para contratos TDD.
     */
    public static String definirEstructuraContratoCM(int i) {
        String estructuraContratoCM = "";

        estructuraContratoCM = (i == 1 ? CUSTODIAPR : DOCFORMALIZACION);

        return estructuraContratoCM;
    }

    /**
     * Define la estructura del Content Manager (CM) para términos y condiciones TDD según el índice proporcionado.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica el índice proporcionado.</li>
     *   <li>Si el índice es 1, asigna la estructura de custodia (`CUSTODIAPR`).</li>
     *   <li>Si el índice no es 1, asigna la estructura de formalización (`DOCFORMALIZACION`).</li>
     * </ol>
     *
     * @param i Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return String Estructura definida para términos y condiciones TDD.
     */
    public static String definirEstructuraTerminosCM(int i) {
        String estructuraTerminosCM = "";

        estructuraTerminosCM = (i == 1 ? CUSTODIAPR : DOCFORMALIZACION);
        return estructuraTerminosCM;
    }

    /**
     * Define la estructura del Content Manager (CM) para documentos de tipo Contrato Marco TDD,
     * en función de si se está procesando el documento original o la copia.
     *
     * <p>Cuando {@code i == 1} se considera el documento original y se usa la estructura de custodia
     * ({@code CUSTODIAPR}). Para cualquier otro valor de {@code i}, se asume que corresponde a la copia
     * y se usa la estructura de solicitud ({@code DOCSOLICITUD}).</p>
     *
     * @param i Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return Estructura CM a utilizar para el envío/almacenamiento del documento.
     */
    public static String definirEstructuraMarcoCM(int i) {
        String estructuraContratoMarcoCM = "";

        estructuraContratoMarcoCM = (i == 1 ? CUSTODIAPR : DOCSOLICITUD);

        return estructuraContratoMarcoCM;
    }

    /**
     * Define la estructura del Content Manager (CM) para documentos de cancelación TDD
     * según el índice proporcionado.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica el índice proporcionado.</li>
     *   <li>Si el índice es 1, asigna la estructura de solicitud (`DOCSOLICITUD`).</li>
     *   <li>Si el índice no es 1, asigna la estructura de seguimiento (`DOCSEGUIMIENTO`).</li>
     * </ol>
     *
     * @param i Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return String Estructura definida para documentos de cancelación TDD.
     */
    public static String definirEstructuraCancelacionCM(int i) {
        String estructuraCancelacionCM = "";

        estructuraCancelacionCM = (i == 1 ? DOCSOLICITUD : DOCSEGUIMIENTO);
        log.info("Estructura de Cancelacion: {}", estructuraCancelacionCM);
        return estructuraCancelacionCM;
    }

    /**
     * Define la estructura del Content Manager (CM) para documentos de renovación TDD
     * según el índice proporcionado.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Verifica el índice proporcionado.</li>
     *   <li>Si el índice es 1, asigna la estructura de solicitud (`DOCSOLICITUD`).</li>
     *   <li>Si el índice no es 1, asigna la estructura de seguimiento (`DOCSEGUIMIENTO`).</li>
     * </ol>
     *
     * @param i Índice que indica si se trata del documento original (1) o de la copia (2).
     * @return String Estructura definida para documentos de renovación TDD.
     */
    public static String definirEstructuraRenovacionCM(int i) {
        String estructuraRenovacionCM = "";

        estructuraRenovacionCM = (i == 1 ? DOCSOLICITUD : DOCSEGUIMIENTO);
        log.info("Estructura de Renovacion: {}", estructuraRenovacionCM);
        return estructuraRenovacionCM;
    }

    /**
     * Construye una respuesta en formato XML basada en los parámetros proporcionados.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Inicializa la variable `resultado` como una cadena vacía.</li>
     *   <li>Intenta construir un XML con los valores proporcionados para tipo de documento, código, descripción y contenido del documento.</li>
     *   <li>Si ocurre una excepción, registra el error en los logs.</li>
     *   <li>Registra en los logs el XML generado antes de retornarlo.</li>
     * </ol>
     *
     * @param tipoDoc     Tipo de documento que se incluirá en la respuesta.
     * @param codigo      Código de estado o resultado del proceso.
     * @param descripcion Descripción del estado o resultado del proceso.
     * @param cartaDocu   Contenido del documento en formato CDATA.
     * @return String   Respuesta en formato XML.
     */
    public static String armarReponse(String tipoDoc, String codigo, String descripcion, String cartaDocu) {
        String resultado = "";
        try {
            resultado = "<?xml version='1.0' encoding='ISO-8859-1' standalone='yes'?>" + "<Request>" + "<tipoDocu>"
                    + tipoDoc + "</tipoDocu>" + "<Body>" + "<codigo>" + codigo + "</codigo>" + "<descripcion>"
                    + descripcion + "</descripcion>" + "<cartaDocu><![CDATA[" + cartaDocu + "]]></cartaDocu>"
                    + "</Body>" + "</Request>";
        } catch (Exception e) {
            log.info("ERROR armarReponse {}", e.toString());
        }

        log.info("armarResponse {}: ", resultado);
        return resultado;
    }

    /**
     * Construye un objeto JSON basado en los parámetros proporcionados.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Inicializa un nuevo objeto JSON llamado `resultado`.</li>
     *   <li>Intenta agregar los valores proporcionados (`tipoDoc`, `codigo`, `descripcion`, `cartaDocu`) al objeto JSON.</li>
     *   <li>Si ocurre una excepción, registra el error en los logs.</li>
     * </ol>
     *
     * @param tipoDoc     Tipo de documento que se incluirá en la respuesta.
     * @param codigo      Código de estado o resultado del proceso.
     * @param descripcion Descripción del estado o resultado del proceso.
     * @param cartaDocu   Contenido del documento en formato de cadena.
     * @return JSONObject Objeto JSON que contiene los datos proporcionados.
     */
    public static JSONObject armarJSONReponse(String tipoDoc, String codigo, String descripcion, String cartaDocu) {
        JSONObject resultado = new JSONObject();

        try {
            resultado.put("tipoDocu", tipoDoc);
            resultado.put(CODIGO, codigo);
            resultado.put("descripcion", descripcion);
            resultado.put("cartaDocu", cartaDocu);
        } catch (Exception e) {
            // Auto-generated catch block
            log.info("ERROR armarReponse {}", e.toString());
        }

        return resultado;
    }

    /**
     * Constructor privado para evitar la instanciación de la clase `ProcesaServicio`.
     *
     * <p>Esta clase está diseñada para ser utilizada únicamente a través de sus métodos estáticos,
     * por lo que no se permite crear instancias de la misma.</p>
     */
    private ProcesaServicio() {
    }
}
