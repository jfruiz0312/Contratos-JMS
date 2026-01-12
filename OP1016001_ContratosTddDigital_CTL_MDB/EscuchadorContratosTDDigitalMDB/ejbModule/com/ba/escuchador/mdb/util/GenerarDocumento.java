package com.ba.escuchador.mdb.util;

import static com.ba.escuchador.mdb.util.Constantes.ERRORSUBIRLATI;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;

import net.sf.jasperreports.engine.*;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.xerces.parsers.DOMParser;

import java.util.Calendar;

import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Font.FontFamily;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.ColumnText;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfGState;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfStamper;

import com.ba.escuchador.mdb.context.DocumentContext;
import com.ba.escuchador.mdb.connection.LatiniaConnectionManager;

public class GenerarDocumento {

    public static final Logger LOG = LogManager.getLogger(GenerarDocumento.class);

    private static final String REF_CONTRACT = Configuracion.getParametro(Constantes.LATINIA_CONTRATO);
    private static final String LOGIN_ENTERPRISE = Configuracion.getParametro(Constantes.LATINIA_LOGIN_ENTERPRISE);
    private static final String DEFAULT_REF_TEMPLATE = Configuracion.getParametro(Constantes.LATINIA_PLANTILLA);

    /**
     * Genera un archivo PDF a partir de un archivo JasperReports y parámetros proporcionados.
     *
     * <p>Este método utiliza JasperReports para compilar un archivo JRXML si el archivo Jasper no existe,
     * llena el reporte con los parámetros proporcionados y exporta el resultado a un archivo PDF.</p>
     *
     * @param reportParams Mapa que contiene los parámetros necesarios para llenar el reporte.
     * @param urljasper    Ruta del archivo Jasper compilado (.jasper).
     * @param urljrxml     Ruta del archivo JRXML fuente (.jrxml).
     * @param src          Ruta donde se generará el archivo PDF.
     * @param tipoDocTDD   Tipo de documento TDD que se está generando.
     * @return File Archivo PDF generado, o null si ocurre un error durante el proceso.
     */
    public static File generarPDF(Map<String, Object> reportParams, String urljasper, String urljrxml, String src,
                                  String tipoDocTDD) {

        File archivo = null;

        try {
            archivo = new File(src);
            File reportFile = new File(urljrxml);
            File reportFileJasper = new File(urljasper);

            LOG.info("********* INICIA GENERACION DE DOCUMENTO PDF *********");

            if (!reportFileJasper.exists()) {
                LOG.info("MDB TDD DIGITAL GenerarDocumento -> generarPDF 1.5-> ");
                JasperCompileManager.compileReportToFile(reportFile.getAbsolutePath());

            }
            LOG.info("generarPDF documento, tipo Documento: {}, reportFileJasper: {}, reportParams {}", tipoDocTDD,
                    reportFileJasper.getAbsoluteFile(), reportParams);

            JasperPrint print = JasperFillManager.fillReport(reportFileJasper.getAbsolutePath(), reportParams,
                    new JREmptyDataSource());
            LOG.info("generarPDF documento, tipo Documento: {}, despues de fillReport, print:{}", tipoDocTDD, print);
            LOG.info("Ruta del archivo a generar: {}", archivo.getAbsolutePath());

            if (print != null) {
                LOG.info("Exportando a PDF...");
                JasperExportManager.exportReportToPdfFile(print, archivo.getAbsolutePath());
            } else {
                LOG.error("El objeto JasperPrint es nulo. No se puede exportar a PDF.");
                return null;
            }

            LOG.info("********* FINALIZA GENERACION DE DOCUMENTO PDF *********");

        } catch (JRException jre) {
            LOG.error("JRException al exportar a PDF: {}", jre.getMessage(), jre);
            return null;
        } catch (RuntimeException e) {
            LOG.error("RuntimeException inesperada: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            LOG.error("Error exportando a PDF ({}): {}", e.getClass().getName(), e.getMessage(), e);
            return null;
        }

        LOG.info("Archivo generado en: {}", archivo.getAbsolutePath());

        return archivo;
    }

    /**
     * Envia documentos y mensajes a Latinia utilizando los datos proporcionados.
     * METODO LEGACY - Mantiene compatibilidad con codigo existente.
     * Se recomienda usar enviarLatiniaV2 con DocumentContext.
     *
     * @param docLatinia Mapa que contiene los datos necesarios para el envio.
     * @return String Codigo de respuesta: "0" si el envio fue exitoso, "1" si ocurrio un error.
     */
    public static String enviarLatinia(Map<String, Object> docLatinia) {
        // Convertir mapa a DocumentContext para usar la nueva implementacion
        DocumentContext ctx = new DocumentContext();
        cargarContextoDesdeMap(ctx, docLatinia);
        return enviarLatiniaV2(ctx);
    }

    /**
     * Envia documentos y mensajes a Latinia utilizando DocumentContext (Thread-Safe).
     *
     * Esta version resuelve el problema de Thread Safety al usar un contexto
     * por transaccion en lugar de variables estaticas compartidas.
     *
     * @param ctx DocumentContext con los datos de la transaccion
     * @return String Codigo de respuesta: "0" si el envio fue exitoso, "1" si ocurrio un error.
     */
    public static String enviarLatiniaV2(DocumentContext ctx) {

        String respEnvioLatinia = "0";

        try {
            LOG.info("Iniciando proceso de envio a Latinia (V2 Thread-Safe)");
            LOG.info("DocumentContext: {}", ctx);

            // Obtener plantilla segun el tipo de documento
            String refTemplate = obtenerPlantillaV2(ctx);

            // Obtener connection manager (singleton)
            LatiniaConnectionManager connectionManager = LatiniaConnectionManager.getInstance();

            String pdfSolicitud = "";
            String pdfContrato = "";
            String pdfTyC = "";
            String pdfCM = "";
            String pdfCC = "";
            String pdfCD = "";
            String pdfCR = "";

            // Subir PDFs al BinaryStore usando el connection manager
            if (ctx.hasCartaDesbloqueo()) {
                LOG.info("Subiendo CartaDesbloqueo al BinaryStore");
                pdfCD = connectionManager.uploadPdfToBinaryStore(ctx.getCartaDesbloqueo(), "522");
            } else if (ctx.hasCartaCancelacion()) {
                LOG.info("Subiendo CartaCancelacion al BinaryStore");
                pdfCC = connectionManager.uploadPdfToBinaryStore(ctx.getCartaCancelacion(), "522");
            } else if (ctx.hasCartaRenovacion()) {
                LOG.info("Subiendo CartaRenovacion al BinaryStore");
                pdfCR = connectionManager.uploadPdfToBinaryStore(ctx.getCartaRenovacion(), "522");
            } else if (ctx.hasCartaSolicitud()) {
                LOG.info("Subiendo documentos de Emision al BinaryStore");
                pdfSolicitud = connectionManager.uploadPdfToBinaryStore(ctx.getCartaSolicitud(), "522");
                pdfContrato = connectionManager.uploadPdfToBinaryStore(ctx.getCartaContrato(), "522");
                pdfTyC = connectionManager.uploadPdfToBinaryStore(ctx.getCartaTyC(), "522");

                if (ctx.hasCartaCM()) {
                    pdfCM = connectionManager.uploadPdfToBinaryStore(ctx.getCartaCM(), "522");
                }
            }

            // Preparar parametros para el mensaje
            EnviosLatinia enviosMensaje = new EnviosLatinia();
            Map<String, String> mapParams = new HashMap<>();
            mapParams.put("numerotarjeta", ctx.getCardLast4());
            mapParams.put("categoriatdd", ctx.getCategoriaTDD());
            mapParams.put("nombrecliente", ctx.getNombreCliente());

            LOG.info("Preparando envio de email");

            HashMap<String, String> obtenerDatosEmail = new HashMap<>();
            obtenerDatosEmail.put("refContract", REF_CONTRACT);
            obtenerDatosEmail.put("refTemplate", refTemplate);
            obtenerDatosEmail.put("loginEnterprise", LOGIN_ENTERPRISE);
            obtenerDatosEmail.put("email", ctx.getCorreoCliente());
            obtenerDatosEmail.put("pdfSolicitud", pdfSolicitud);
            obtenerDatosEmail.put("pdfContrato", pdfContrato);
            obtenerDatosEmail.put("pdfTyC", pdfTyC);
            obtenerDatosEmail.put("pdfCM", pdfCM);
            obtenerDatosEmail.put("pdfCC", pdfCC);
            obtenerDatosEmail.put("pdfCD", pdfCD);
            obtenerDatosEmail.put("pdfCR", pdfCR);

            LOG.info("********* INICIA EL MAPEO DE DATOS ENVIO DE EMAIL A LATINIA *********");
            for (Map.Entry<String, String> entry : obtenerDatosEmail.entrySet()) {
                LOG.info("{} => {}", entry.getKey(), entry.getValue());
            }

            // Enviar email usando connection manager
            String msn = enviosMensaje.sendMsgEMAIL(mapParams, obtenerDatosEmail);
            connectionManager.sendMessage(msn);
            LOG.info("Email enviado");

            // Enviar SMS si hay telefono
            if (!ctx.getTelefono().isEmpty()) {
                LOG.info("Preparando mensaje de texto");
                String msnTexto = enviosMensaje.sendMsn(LOGIN_ENTERPRISE, REF_CONTRACT, refTemplate, ctx.getTelefono(), mapParams);
                connectionManager.sendMessage(msnTexto);
                LOG.info("Mensaje de texto enviado");
            }

        } catch (Exception e) {
            LOG.error(ERRORSUBIRLATI, e.getMessage());
            respEnvioLatinia = "1";
        }

        return respEnvioLatinia;
    }

    /**
     * Carga datos desde un Map al DocumentContext.
     * Usado para mantener compatibilidad con el metodo enviarLatinia legacy.
     */
    private static void cargarContextoDesdeMap(DocumentContext ctx, Map<String, Object> docLatinia) {
        ctx.setCartaCancelacion((byte[]) docLatinia.get("CartaCancelacion"));
        ctx.setCartaDesbloqueo((byte[]) docLatinia.get("CartaDesbloqueo"));
        ctx.setCartaSolicitud((byte[]) docLatinia.get("CartaSolicitud"));
        ctx.setCartaContrato((byte[]) docLatinia.get("CartaContrato"));
        ctx.setCartaTyC((byte[]) docLatinia.get("cartaTyC"));
        ctx.setCartaCM((byte[]) docLatinia.get("cartaCM"));
        ctx.setCartaRenovacion((byte[]) docLatinia.get("CartaRenovacion"));

        // Cargar datos del cliente segun el tipo de documento
        if (ctx.hasCartaDesbloqueo()) {
            Object tel = docLatinia.get("telefono");
            ctx.setTelefono(tel != null ? tel.toString() : "");
        }

        if (ctx.hasCartaCancelacion() || ctx.hasCartaRenovacion()) {
            Object nombre = docLatinia.get("nombreCliente");
            ctx.setNombreCliente(nombre != null ? nombre.toString() : "");
        }

        if (!ctx.hasCartaDesbloqueo() && !ctx.hasCartaCancelacion() && !ctx.hasCartaRenovacion()) {
            Object cat = docLatinia.get("categoriaTDD");
            ctx.setCategoriaTDD(cat != null ? cat.toString() : "");
        }

        Object correo = docLatinia.get("correoCliente");
        ctx.setCorreoCliente(correo != null ? correo.toString() : "");

        Object card = docLatinia.get("cardLast4");
        ctx.setCardLast4(card != null ? card.toString() : "");

        LOG.info("Contexto cargado desde Map: {}", ctx);
    }

    /**
     * Determina la plantilla de Latinia segun el tipo de documento (Thread-Safe).
     */
    private static String obtenerPlantillaV2(DocumentContext ctx) {
        String refTemplate = DEFAULT_REF_TEMPLATE;

        if (ctx.hasCartaCancelacion()) {
            refTemplate = Configuracion.getParametro(Constantes.LATINIA_PLANTILLA_CANCELACION);
        } else if (ctx.hasCartaDesbloqueo()) {
            refTemplate = Configuracion.getParametro(Constantes.LATINIA_PLANTILLA_DESBLOQUEO);
        } else if (ctx.hasCartaRenovacion()) {
            refTemplate = Configuracion.getParametro(Constantes.LATINIA_PLANTILLA_RENOVACION);
        }

        LOG.info("Plantilla seleccionada: {}", refTemplate);
        return refTemplate;
    }

    /**
     * Procesa una respuesta XML y extrae el contenido del primer nodo <V>.
     *
     * <p>Este método analiza una cadena XML proporcionada, busca nodos con la etiqueta <V>
     * y devuelve el contenido del primer nodo encontrado. Si la respuesta es nula, está vacía
     * o no contiene nodos <V>, se registra un mensaje informativo y se devuelve null.</p>
     *
     * @param respuesta Cadena XML que contiene la respuesta a procesar.
     * @return String Contenido del primer nodo <V> encontrado, o null si no se encuentra.
     */
    public static String obtenerResponse(String respuesta) {
        String valor = null;

        if (respuesta == null || respuesta.trim().isEmpty()) {
            LOG.info("La respuesta XML está vacía.");
            return null;
        }

        try {
            DOMParser parser = new DOMParser();
            parser.parse(new InputSource(new StringReader(respuesta)));
            Document doc = parser.getDocument();

            NodeList vNodes = doc.getElementsByTagName("V");
            if (vNodes != null && vNodes.getLength() > 0) {
                valor = vNodes.item(0).getTextContent();
                LOG.info("idContetManager :{} ", valor);

            } else {
                LOG.info("Nodo <V> no encontrado.");
            }
        } catch (SAXException | IOException e) {
            LOG.error("Error procesando XML: {}", e.getMessage(), e);
        }

        return valor;
    }

    /**
     * Agrega una marca de agua de texto a un archivo PDF existente y guarda el resultado en un nuevo archivo.
     *
     * <p>Este método lee un archivo PDF de origen, recorre todas sus páginas y agrega una marca de agua
     * con el texto "Copia Cliente" en el centro de cada página. La marca de agua tiene una opacidad
     * configurada para que sea semitransparente.</p>
     *
     * @param src  Ruta del archivo PDF de origen.
     * @param dest Ruta donde se guardará el archivo PDF con la marca de agua aplicada.
     * @throws IOException       Si ocurre un error al leer o escribir los archivos.
     * @throws DocumentException Si ocurre un error al manipular el contenido del PDF.
     */
    public static void manipulatePdf2(String src, String dest) throws IOException, DocumentException {
        PdfReader reader = new PdfReader(src);
        int n = reader.getNumberOfPages();
        PdfStamper stamper = new PdfStamper(reader, Files.newOutputStream(Paths.get(dest)));
        stamper.setRotateContents(false);
        // text watermark
        Font f = new Font(FontFamily.HELVETICA, 40);
        Phrase p = new Phrase("                     Copia Cliente", f);
        PdfGState gs1 = new PdfGState();
        gs1.setFillOpacity(0.13f);
        // properties
        PdfContentByte over;
        // loop over every page
        for (int i = 1; i <= n; i++) {
            over = stamper.getOverContent(i);
            over.saveState();
            over.setGState(gs1);
            ColumnText.showTextAligned(over, Element.ALIGN_CENTER, p, 300, 350, -300);

            over.restoreState();
        }
        stamper.close();
        reader.close();
    }

    /**
     * Construye una solicitud XML para el sistema de gestión de contenido (CM) utilizando los datos proporcionados.
     *
     * <p>Este método toma un mapa de parámetros de entrada, extrae los valores necesarios y genera
     * un XML con la estructura requerida para realizar una consulta por cliente en el sistema CM.</p>
     *
     * @param requestDocumentoCM Mapa que contiene los parámetros necesarios para construir la solicitud.
     *                           Las claves esperadas incluyen:
     *                           <ul>
     *                               <li>"numeroUnico" - Número único del cliente.</li>
     *                               <li>"referencia" - Referencia asociada al cliente.</li>
     *                               <li>"codDocumento" - Código del tipo de documento.</li>
     *                               <li>"docBase64" - Documento en formato Base64.</li>
     *                               <li>"estructuraCM" - Grupo de seguridad del documento.</li>
     *                               <li>"codProducto" - Código del producto asociado.</li>
     *                           </ul>
     * @return String Representación en formato XML de la solicitud generada.
     */
    public static String armarRequestDocumentoCM(Map<String, String> requestDocumentoCM) {
        String xml = "";

        String numeroUnico = requestDocumentoCM.getOrDefault("numeroUnico", "");
        String referencia = requestDocumentoCM.getOrDefault("referencia", "");
        String codDocumento = requestDocumentoCM.getOrDefault("codDocumento", "");
        String docBase64 = requestDocumentoCM.getOrDefault("docBase64", "");
        String dSecurityGroup = requestDocumentoCM.getOrDefault("estructuraCM", "");
        String codProducto = requestDocumentoCM.getOrDefault("codProducto", "");

        Calendar calendario = Calendar.getInstance();
        SimpleDateFormat formatoFechaCorte = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
        String fechaCorte = formatoFechaCorte.format(calendario.getTime());
        String mes = String.format("%02d", calendario.get(Calendar.MONTH) + 1);
        String anio = String.valueOf(calendario.get(Calendar.YEAR));

        String xTxtCodBarra = "";
        String xTxtDistribucion = "E";
        String dFormat = ".pdf";

        // Construcción del XML

        xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<Request>" +
                "<id>ConsultaPorCliente</id>" +
                "<idTransaccion/>" +
                "<fechahora/>" +
                "<usuario/>" +
                "<locacionUsuario/>" +
                "<agencia/>" +
                "<sistema/>" +
                "<programa/>" +
                "<referencia/>" +
                "<cliente/>" +
                "<cuenta/>" +
                "<tarjeta/>" +
                "<bousr/>" +
                "<proveedorServicio>CONECTOR_ORACLE_LOAD_WCC</proveedorServicio>" +
                "<EntornoInfo>" +
                "<RequestInfraestructura operacion=\"obtenerResultados\"/>" +
                "<conector>CONECTOR_ORACLE_LOAD_WCC</conector>" +
                "<recurso>ConsultaPorCliente</recurso>" +
                "<ConfiguracionPerfil/>" +
                "<Usuario u=\"NOSPEC\" n=\"NOSPEC\"/>" +
                "</EntornoInfo>" +
                "<Body>" +
                "<xNumCliente>" + numeroUnico + "</xNumCliente>" +
                "<xTxtReferencia>" + referencia + "</xTxtReferencia>" +
                "<xtxtMonth>" + mes + "</xtxtMonth>" +
                "<xTxtTipoProducto>" + codDocumento + "</xTxtTipoProducto>" +
                "<xFecCorte>" + fechaCorte + "</xFecCorte>" +
                "<xTxtAnio>" + anio + "</xTxtAnio>" +
                "<xTxtCodBarra>" + xTxtCodBarra + "</xTxtCodBarra>" +
                "<base64>" + docBase64 + "</base64>" +
                "<xTxtDistribucion>" + xTxtDistribucion + "</xTxtDistribucion>" +
                "<dSecurityGroup>" + dSecurityGroup + "</dSecurityGroup>" +
                "<xTxtCodProducto>" + codProducto + "</xTxtCodProducto>" +
                "<dFormat>" + dFormat + "</dFormat>" +
                "</Body>" +
                "</Request>";
        LOG.info("Request a enviar al CM TDD DIGITAL: {}", xml);

        return xml;
    }

    /**
     * Constructor privado para evitar la instanciación de la clase `GenerarDocumento`.
     *
     * <p>Esta clase está diseñada para ser utilizada únicamente a través de sus métodos estáticos,
     * por lo que no se permite crear instancias de la misma.</p>
     */
    private GenerarDocumento() {
    }
}
