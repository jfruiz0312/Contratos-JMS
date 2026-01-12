package com.ba.escuchador.mdb.ejb;

import static com.ba.escuchador.mdb.util.Constantes.CARTACANCELACION;
import static com.ba.escuchador.mdb.util.Constantes.CARTARENOVACION;
import static com.ba.escuchador.mdb.util.Constantes.CARTADOCU;
import static com.ba.escuchador.mdb.util.Constantes.CMCOPI;
import static com.ba.escuchador.mdb.util.Constantes.CMORI;
import static com.ba.escuchador.mdb.util.Constantes.COD00000;
import static com.ba.escuchador.mdb.util.Constantes.COD00001;
import static com.ba.escuchador.mdb.util.Constantes.CODDOCU;
import static com.ba.escuchador.mdb.util.Constantes.CODIGO;
import static com.ba.escuchador.mdb.util.Constantes.CONTRATOCOPI;
import static com.ba.escuchador.mdb.util.Constantes.CONTRATOORI;
import static com.ba.escuchador.mdb.util.Constantes.ENVIRESMQ;
import static com.ba.escuchador.mdb.util.Constantes.ENVIRESMQINT;
import static com.ba.escuchador.mdb.util.Constantes.ENVIRESMQRET;
import static com.ba.escuchador.mdb.util.Constantes.ERRORCARDOCUCM;
import static com.ba.escuchador.mdb.util.Constantes.ERRORCARDOCUCMLATI;
import static com.ba.escuchador.mdb.util.Constantes.ERRORCARDOCULATI;
import static com.ba.escuchador.mdb.util.Constantes.ERRORGENDOCU;
import static com.ba.escuchador.mdb.util.Constantes.ERRORMQ;
import static com.ba.escuchador.mdb.util.Constantes.EXITO;
import static com.ba.escuchador.mdb.util.Constantes.FALLOAMBOS;
import static com.ba.escuchador.mdb.util.Constantes.FALLOCOPI;
import static com.ba.escuchador.mdb.util.Constantes.FALLOORI;
import static com.ba.escuchador.mdb.util.Constantes.MQERROR;
import static com.ba.escuchador.mdb.util.Constantes.NOGENDOCU;
import static com.ba.escuchador.mdb.util.Constantes.NOMBRECLIENTE;
import static com.ba.escuchador.mdb.util.Constantes.NOMDOCU;
import static com.ba.escuchador.mdb.util.Constantes.NUMMAXREINTENTO;
import static com.ba.escuchador.mdb.util.Constantes.NUMMAXREINTENTOLOG;
import static com.ba.escuchador.mdb.util.Constantes.PCORREOCLIENTE;
import static com.ba.escuchador.mdb.util.Constantes.PFLAGLATINIA;
import static com.ba.escuchador.mdb.util.Constantes.PNOMBRECLIENTE;
import static com.ba.escuchador.mdb.util.Constantes.PNUMINTENTO;
import static com.ba.escuchador.mdb.util.Constantes.PNUMTAR;
import static com.ba.escuchador.mdb.util.Constantes.SOLICOPI;
import static com.ba.escuchador.mdb.util.Constantes.SOLIORI;
import static com.ba.escuchador.mdb.util.Constantes.TAGLATI;
import static com.ba.escuchador.mdb.util.Constantes.TERMICOPI;
import static com.ba.escuchador.mdb.util.Constantes.TERMIORI;
import static com.ba.escuchador.mdb.util.Constantes.CARPETATEMPORALES;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

import javax.ejb.MessageDrivenBean;
import javax.ejb.MessageDrivenContext;
import javax.jms.MessageListener;
import javax.jms.TextMessage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import com.ba.escuchador.mdb.parser.ProcesaServicio;
import com.ba.escuchador.mdb.parser.ValidarCancelacionTDD;
import com.ba.escuchador.mdb.parser.ValidarRenovacionTDD;
import com.ba.escuchador.mdb.parser.ValidarContratosTDD;
import com.ba.escuchador.mdb.parser.ValidarDesbloqueoTDD;
import com.ba.escuchador.mdb.util.Configuracion;
import com.ba.escuchador.mdb.util.Constantes;
import com.ba.escuchador.mdb.util.GenerarDocumento;
import com.ba.escuchador.mdb.util.Utils;
import com.ba.escuchador.mdb.context.DocumentContext;
import com.ibm.mq.MQEnvironment;
import com.ibm.mq.MQException;
import com.ibm.mq.MQMessage;
import com.ibm.mq.MQPutMessageOptions;
import com.ibm.mq.MQQueue;
import com.ibm.mq.MQQueueManager;

@SuppressWarnings("serial")
public class EscuchadorBean implements MessageDrivenBean, MessageListener {

	private static Logger log = LogManager.getLogger(EscuchadorBean.class);

	static ArrayList<String> list = new ArrayList<>();
	File validarTrama;
	public String esDemanda;
	private MessageDrivenContext fMessageDrivenCtx;

	// Variables MQ
	static String ipmq = null;
	static int portmq = 0;
	static String qmanager = null;
	static String chanelmq = null;
	static String qreqmq = null;
	static String qresmq = null;
	static String qreqcoremq = null;
	static String qrescoremq = null;
	static int timeoutmq = 0;
	static String keyString = null;

	// Variables para datos dentro de correo electronico Contratos
	private String categoriaTDD = "";

	// NOTA: Estas variables estaticas son limpiadas al inicio de onMessage() pero
	// aun representan un riesgo de concurrencia si multiples threads acceden simultaneamente.
	// TODO: Refactorizar a variables locales o de instancia para mayor seguridad.
	// El envio a Latinia ya usa DocumentContext (thread-safe) via crearDocumentContext().
	protected static final Map<String, Object> documentoParams = new HashMap<>();
	protected static final Map<String, Object> docLatinia = new HashMap<>();
	protected static final Map<String, Object> parametros = new HashMap<>();
	protected static final Map<String, Object> contratoParams = new HashMap<>();
	protected static final Map<String, Object> erroresMQ = new HashMap<>();

	public MessageDrivenContext getMessageDrivenContext() {
		return this.fMessageDrivenCtx;
	}

	public void setMessageDrivenContext(MessageDrivenContext ctx) {
		this.fMessageDrivenCtx = ctx;
	}

	public void ejbCreate() {

		Configuracion.inicializar();

		InputStream is = null;

		try {
			is = getClass().getClassLoader().getResourceAsStream("conectoresLocalesWS.properties");
		} catch (Exception var13) {
			log.info("Error al cargar archivo conectoresLocalesWS.properties");
		} finally {
			if (is != null) {
				try {
					is.close();
				} catch (Exception var12) {
					log.info("Error al cerrar archivo conectoresLocalesWS.properties");
				}
			}

		}
	}

	public static byte[] toByteArray(InputStream in) throws IOException {

		ByteArrayOutputStream os = new ByteArrayOutputStream();

		byte[] buffer = new byte[1024];
		int len;

		// read bytes from the input stream and store them in buffer
		while ((len = in.read(buffer)) != -1) {
			// write bytes from the buffer into output stream
			os.write(buffer, 0, len);
		}

		return os.toByteArray();
	}

	// Variable para generacion y envio de Contrato Marco
	private String flagContratoMarco = "";

	private String intento = "";
	private String flagLatinia = "";
	private String tagLatinia = "0";
	private String tramaResponse = "";
	private String contenido = "";
	private String contenido2 = "";

	// VARIABLES PARA PROCESAR DOCUMENTOS
	private String codigoResponse = "";
	private String tagDesblo = "0";
	private String tagDesbloCopi = "0";
	private String tagCancel = "0";
	private String tagCancelCopi = "0";
	private String tagSolicitud = "0";
	private String tagSoliCopi = "0";
	private String tagRenova = "0";
	private String tagRenovaCopi = "0";

	String tagCmOri = "0";
	String tagCmCopi = "0";
	String tagTcOri = "0";
	String tagTcCopi = "0";
	String tagContrato = "0";
	String tagContraCopi = "0";

	private byte[] correlationId = null;

	public void onMessage(javax.jms.Message msg) {
		log.info(
				"____________________________________________________________________________________________________________________________________________________");
		log.info("********* onMessage EscuchadorContratosTDD *********");
		TextMessage mensaje = null;
		// Indicadores para resguardo exitoso en Content Manager
		int numeroIntento = 0;
		int puertoCore = 0;
		String[] contratoResponse = new String[1];

		byte[] cartaSolicitud = null;
		byte[] cartaContratoTDD = null;
		byte[] cartaContratoMarco = null;
		byte[] terminosTDD = null;

		byte[] cartaCancelacion = null;
		byte[] cartaRenovacion = null;
		byte[] comprobanteDesbloqueo = null;
		// Limpiando valores globales
		documentoParams.clear();
        contratoParams.clear();
		docLatinia.clear();
		parametros.clear();
		erroresMQ.clear();
		try {
			String puerto = Configuracion.getParametro(Constantes.BROKER_PUERTO_CORE);
			int puertoCore1 = Integer.parseInt(puerto);
			puertoCore = puertoCore1;

			String hostCore = Configuracion.getParametro(Constantes.BROKER_HOST_CORE);
			String managerCore = Configuracion.getParametro(Constantes.BROKER_MANAGER_CORE);
			String canalCore = Configuracion.getParametro(Constantes.BROKER_CANAL_CORE);
			String colareqCore = Configuracion.getParametro(Constantes.BROKER_REQ_CORE);
			String colarspCore = Configuracion.getParametro(Constantes.BROKER_RES_CORE);
			String ipUsuario = Constantes.IPUSUARIO;
			String idServicio = Constantes.IDSERVICIO;
			String agencia = Constantes.AGENCIA;
			String userDomain = Constantes.USERDOMAIN;

			if (msg instanceof TextMessage) {
				mensaje = (TextMessage) msg;
				String msgId = mensaje.getJMSCorrelationID();
				if (msgId != null) {
					correlationId = mensaje.getJMSCorrelationIDAsBytes();
				} else {
					msgId = mensaje.getJMSMessageID();
					if (msgId != null && msgId.startsWith("ID:")) {
						msgId = msgId.substring(3);
						correlationId = Utils.hexStringToByteArray(msgId);
					}
				}

				// Inicia tratamiento del mensaje
				contenido = mensaje.getText();
				log.info("********* INICIO DE GENERACION DOCUMENTOS TDD DIGITAL *********");
				log.info("correlationID PARA TDD DIGITAL ---> {}", correlationId);
				log.info("Trama recibida: {}", contenido);

				String[] param = Utils.obtenerParametros(contenido);

				// Indicador de documento a generar
				String indicadorDocumento = param[0];
				log.info("indicadorDocumento: {}", indicadorDocumento);
				docLatinia.put("CartaSolicitud", cartaSolicitud);
				docLatinia.put("CartaContrato", cartaContratoTDD);
				docLatinia.put("CartaTyC", terminosTDD);
				docLatinia.put("CartaCM", cartaContratoMarco);
				docLatinia.put(CARTACANCELACION, cartaCancelacion);
				docLatinia.put(CARTARENOVACION, cartaRenovacion);
				docLatinia.put("CartaDesbloqueo", comprobanteDesbloqueo);

				extraerData(indicadorDocumento, contenido);
				extraerDataGeneral();

				parametros.put("canalCore", canalCore);
				parametros.put("ipUsuario", ipUsuario);
				parametros.put("hostCore", hostCore);
				parametros.put("managerCore", managerCore);
				parametros.put("puertoCore", puertoCore);
				parametros.put("colareqCore", colareqCore);
				parametros.put("colarspCore", colarspCore);
				parametros.put("idServicio", idServicio);
				parametros.put("agencia", agencia);
				parametros.put("userDomain", userDomain);

				numeroIntento = Integer.parseInt(intento);
				// Validando que exista carpeta temporal de documentos
				File carpeta = new File(CARPETATEMPORALES);


                try (Stream<Path> s = Files.walk(Paths.get("/home/tddDigital/reportesLocales"))) { s.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete); }

				if (!carpeta.exists()) {
					carpeta.mkdir();
				}
				// Verificando que sea contrato de desbloqueo
				procesarDocumentos(numeroIntento, indicadorDocumento);
				// If tru
				log.info("********* FIN DE GENERACION DOCUMENTOS *********");

			} else {
				tramaResponse = "3" + COD00001 + Utils.completeRightWith("El mensaje no es valido", ' ', 100)
						+ contenido;
				log.info("MD Tokenization xmlResponseElse: {}", contratoResponse[1]);
			}

		} catch (Exception e) {
			log.info("Error en el EscuchadorBean onMessage.java {}", e.toString());
			tramaResponse = numeroIntento + COD00001 + Utils.completeRightWith(" Error en trama request", ' ', 100)
					+ contenido;
		} finally {
			log.info("RESPUESTA MDB CONTRATOS TDD Digital ==> {}", tramaResponse);

		}

	}

	public void extraerData(String indicador, String contenido) {
		log.info("INDICADOR {}  ", indicador);
		if (indicador.equalsIgnoreCase("D")) {
			ValidarDesbloqueoTDD.validarCartaDesbloqueoTDD(contenido, documentoParams);
			if (!documentoParams.isEmpty()) {
				String telefono = documentoParams.get("pTelefono").toString().trim();
				docLatinia.put("telefono", telefono);
				String nombreCliente = documentoParams.get(PNOMBRECLIENTE).toString().trim();
				docLatinia.put(NOMBRECLIENTE, nombreCliente);
			}
		} else if (indicador.equalsIgnoreCase("C")) {
			ValidarCancelacionTDD.validarCartaCancelacionTDD(contenido, documentoParams);
			String nombreCliente = documentoParams.get(PNOMBRECLIENTE).toString().trim();
			docLatinia.put("nombreCliente", nombreCliente);

		} else if (indicador.equalsIgnoreCase("R")) {
			ValidarRenovacionTDD.validarCartaRenovacionTDD(contenido, documentoParams);
			String nombreCliente = documentoParams.get(PNOMBRECLIENTE).toString().trim();
			docLatinia.put("nombreCliente", nombreCliente);

		} else {
            log.info("Flujo validar contratos TDD");
			ValidarContratosTDD.validarSolcitudTDD(contenido, documentoParams);
            log.info("CategoriaTDD antes de asignar desde documentoParams: {}", categoriaTDD);

            if (!documentoParams.isEmpty()) {
                log.info("documentoParams no esta vacio");
				categoriaTDD = documentoParams.get("pCodprod").toString();
			}
            categoriaTDD = categoriaTDD.equalsIgnoreCase("0101") ? "Clásica" : "Preferencial";
            log.info("CategoriaTDD despues de asignar valor por defecto: {}", categoriaTDD);
			if (!documentoParams.isEmpty()) {
				flagContratoMarco = documentoParams.get("pFlagContratoMarco").toString().trim();
			}
			if (!documentoParams.isEmpty()) {
				intento = documentoParams.get(PNUMINTENTO).toString();
                log.info("extraerData() - documentoParams no esta vacio, numero de intento: {}", intento);
            }

            docLatinia.put("categoriaTDD", categoriaTDD);
            log.info("categoriaTDD despues de asignar valor legible: {}", categoriaTDD);
		}
	}

	public void extraerDataGeneral() {
		if (!documentoParams.isEmpty()) {
			intento = documentoParams.get(PNUMINTENTO).toString();
            log.info("extraerDataGeneral() - documentoParams no esta vacio, numero de intento: {}", intento);
		}
		if (!documentoParams.isEmpty()) {
			String correoCliente = documentoParams.get(PCORREOCLIENTE).toString().trim();
			docLatinia.put("correoCliente", correoCliente);
		}
		if (!documentoParams.isEmpty()) {
			String cardLast4 = documentoParams.get(PNUMTAR).toString().trim();
			cardLast4 = cardLast4.substring(12, 16);
			docLatinia.put("cardLast4", cardLast4);
		}
		if (!documentoParams.isEmpty()) {
			flagLatinia = documentoParams.get(PFLAGLATINIA).toString();
		}
	}

	public void procesarDesbloqueo() throws URISyntaxException {
		byte[] comprobanteDesbloqueo = null;
		int intento1 = Integer.parseInt(intento);
		intento1++;

		Map<String, Object> activacionCM = new HashMap<>();
		activacionCM.put(CODDOCU, "SOL22");
		activacionCM.put(NOMDOCU, "CARTA DESBLOQUEO TDD");
		String documento = "jaspers/comprobanteDesbloqueoTDD";
		// url del reporte
		String urljasper = obtenerJaspers(documento);
		String urljrxml = obtenerJrxml(documento);
		String tipoDocTDD = "DesbloqueoTDD";
		JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
				tipoDocTDD, activacionCM);
		// respuesta de la generacion del documento
		codigoResponse = jsonResponse.get(CODIGO).toString().trim();
		comprobanteDesbloqueo = jsonResponse.get(CARTADOCU).toString().trim().getBytes();
		if (!codigoResponse.equalsIgnoreCase(NOGENDOCU)) {
			if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
				tagDesblo = "1";
			}
			if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
				tagDesbloCopi = "1";
			}
			if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
				tagDesblo = "1";
				tagDesbloCopi = "1";
			}
			docLatinia.put("CartaDesbloqueo", comprobanteDesbloqueo);
			enviarCorreo();
			log.info(TAGLATI, tagLatinia);
			armarRespuesta2Documentos(tagDesblo, tagDesbloCopi, intento1);
		} else {
			armarRespuestaError2Docs(intento1);
		}

		jsonResponse.put("flag", false);
	}

	public void procesarCancelacion() throws URISyntaxException {
		byte[] comprobanteCancelacion = null;
		int intento1 = Integer.parseInt(intento);
		intento1++;

		Map<String, Object> cancelacionCM = new HashMap<>();
		cancelacionCM.put(CODDOCU, "SOL29");
		cancelacionCM.put(NOMDOCU, "CARTA CANCELACION TDD");
		String documento = "jaspers/CartaCancelacion";
		// url del reporte
		String urljasper = obtenerJaspers(documento);
		String urljrxml = obtenerJrxml(documento);
		// tipo de doc
		String tipoDocTDD = "CancelacionTDD";
		JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
				tipoDocTDD, cancelacionCM);
		// respuesta de la generacion del documento
		codigoResponse = jsonResponse.get(CODIGO).toString().trim();
		if (!codigoResponse.equalsIgnoreCase(NOGENDOCU)) {
			comprobanteCancelacion = jsonResponse.get(CARTADOCU).toString().getBytes();

			if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
				tagCancel = "1";
			}
			if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
				tagCancelCopi = "1";
			}
			if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
				tagCancel = "1";
				tagCancelCopi = "1";
			}

			docLatinia.put(CARTACANCELACION, comprobanteCancelacion);
			enviarCorreo();
			log.info(TAGLATI, tagLatinia);
			armarRespuesta2Documentos(tagCancel, tagCancelCopi, intento1);
		} else {
			armarRespuestaError2Docs(intento1);
		}
	}
	
	public void procesarRenovacion() throws URISyntaxException {

		byte[] comprobanteRenovacion = null;
		int intento1 = Integer.parseInt(intento);
		intento1++;

		Map<String, Object> renovacionCM = new HashMap<>();
		renovacionCM.put(CODDOCU, "SOL31");
		renovacionCM.put(NOMDOCU, "CARTA RENOVACION TDD");
		String documento = "jaspers/CartaRenovacion";
		// url del reporte
		String urljasper = obtenerJaspers(documento);
		String urljrxml = obtenerJrxml(documento);
		// tipo de doc
		String tipoDocTDD = "RenovacionTDD";

		JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
				tipoDocTDD, renovacionCM);
		// respuesta de la generacion del documento
		codigoResponse = jsonResponse.get(CODIGO).toString().trim();
		if (!codigoResponse.equalsIgnoreCase(NOGENDOCU)) {//900002
			comprobanteRenovacion = jsonResponse.get(CARTADOCU).toString().getBytes();

			if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
				tagRenova = "1";
			}
			if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
				tagRenovaCopi = "1";
			}
			if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
				tagRenova = "1";
				tagRenovaCopi = "1";
			}
			docLatinia.put(CARTARENOVACION, comprobanteRenovacion);
			enviarCorreo();
			log.info(TAGLATI, tagLatinia);
			armarRespuesta2Documentos(tagRenova, tagRenovaCopi, intento1);
		} else {
			armarRespuestaError2Docs(intento1);
		}
	}
	
	public JSONObject procesarSolicitudCM() {
        try {
            log.info("Iniciando proceso de generacion de Solicitud CM");

            Map<String, Object> solicitudCM = new HashMap<>();
            solicitudCM.put(CODDOCU, "SOL01");
            solicitudCM.put(NOMDOCU, "SOLICITUD DE TARJETA DE DEBITO");

            log.info("Obteniendo rutas de los reportes Jasper y JRXML");

            String documento = "jaspers/RptSolicitudTDD_F2F";

            String urljasper = obtenerJaspers(documento);
            String urljrxml = obtenerJrxml(documento);

            log.info("Rutas obtenidas: urljasper = {}, urljrxml = {}", urljasper, urljrxml);
            String tipoDocTDD = "SolicitudTDD";


            JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
                    tipoDocTDD, solicitudCM);

            // respuesta de la generacion del documento
            codigoResponse = jsonResponse.get(CODIGO).toString().trim();

            if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
                tagSolicitud = "1";
            }
            if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
                tagSoliCopi = "1";
            }
            if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
                tagSolicitud = "1";
                tagSoliCopi = "1";
            }

            jsonResponse.append("tagSolicitud", tagSolicitud);
            jsonResponse.append("tagSoliCopi", tagSoliCopi);

            log.info("Fin del proceso de generacion de Solicitud CM");
            return jsonResponse;
        } catch (Exception e) {
            log.error("Error en procesarSolicitudCM(), no se pudo procesar la solicitud CM: {}", e.getMessage());
            return new JSONObject().put(CODIGO, "ERROR").put("mensaje", "Error al procesar la solicitud CM");
        }

	}

	public JSONObject procesarContratoCM() throws URISyntaxException {

		Map<String, Object> contratoCM = new HashMap<>();
		contratoCM.put(CODDOCU, "DOL01");
		contratoCM.put(NOMDOCU, "CONTRATO DE TARJETA DE DEBITO");
		String documento = "jaspers/contratoTDD";
		// url del reporte
		String urljasper = obtenerJaspers(documento);
		String urljrxml = obtenerJrxml(documento);
		// tipo de doc
		String tipoDocTDD = "ContratoTDD";
		JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
				tipoDocTDD, contratoCM);
		// respuesta de la generacion del documento
		codigoResponse = jsonResponse.get(CODIGO).toString().trim();

		if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
			tagContrato = "1";
		}
		if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
			tagContraCopi = "1";
		}
		if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
			tagContrato = "1";
			tagContraCopi = "1";
		}

		jsonResponse.append("tagContrato", tagContrato);
		jsonResponse.append("tagContraCopi", tagContraCopi);

		return jsonResponse;
	}

	public JSONObject procesarTerminosCM() throws URISyntaxException {
		Map<String, Object> terminosCM = new HashMap<>();
		terminosCM.put(CODDOCU, "DDA02");
		terminosCM.put(NOMDOCU, "TERMINOS Y CONDICIONES TARJETA DE DEBITO");
		String documento = "jaspers/TerminosCondicionesTDDigital";
		// url del reporte
		String urljasper = obtenerJaspers(documento);
		String urljrxml = obtenerJrxml(documento);
		// tipo de doc
		String tipoDocTDD = "TerminosTDD";
		JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
				tipoDocTDD, terminosCM);
		// respuesta de la generacion del documento
		codigoResponse = jsonResponse.get(CODIGO).toString().trim();

		if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
			tagTcOri = "1";
		}
		if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
			tagTcCopi = "1";
		}
		if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
			tagTcOri = "1";
			tagTcCopi = "1";
		}

		jsonResponse.append("tagTcOri", tagTcOri);
		jsonResponse.append("tagTcCopi", tagTcCopi);

		return jsonResponse;
	}

	public JSONObject procesarContratoMarcoCM() throws URISyntaxException {

		Map<String, Object> contratoMarcoCM = new HashMap<>();
		contratoMarcoCM.put(CODDOCU, "CMARC");
		contratoMarcoCM.put(NOMDOCU, "CONTRATO MARCO");
		String documento = "jaspers/ContratoMarco";
		// url del reporte
		String urljasper = obtenerJaspers(documento);
		String urljrxml = obtenerJrxml(documento);
		// tipo de doc
		String tipoDocTDD = "ContratoMarco";
		JSONObject jsonResponse = ProcesaServicio.generarDocumentoTDD(parametros, documentoParams, urljasper, urljrxml,
				tipoDocTDD, contratoMarcoCM);
		// respuesta de la generacion del documento
		codigoResponse = jsonResponse.get(CODIGO).toString().trim();

		if (FALLOORI.equals(codigoResponse)) { // 900008 fallo original
			tagCmOri = "1";
		}
		if (FALLOCOPI.equals(codigoResponse)) { // 900009 fallo copia
			tagCmCopi = "1";
		}
		if (FALLOAMBOS.equals(codigoResponse)) { // 900010 ambos fallaron
			tagCmOri = "1";
			tagCmCopi = "1";
		}

		jsonResponse.append("tagCmOri", tagCmOri);
		jsonResponse.append("tagCmCopi", tagCmCopi);

		return jsonResponse;
	}

	public void procesarEmision() throws URISyntaxException {
        try {

            log.info("Iniciando proceso de emision de documentos TDD");

            byte[] cartaSolicitud = null;
            byte[] cartaContratoTDD = null;
            byte[] cartaContratoMarco = null;
            byte[] terminosTDD = null;
            String codigoResponseSoli = "";
            String codigoResponseContra = "";
            String codigoResponseTermin = "";
            String codigoResponseCM = "";

            int intento1 = Integer.parseInt(intento);
            intento1++;

            log.info("log antes de procesar solicitud CM");
            log.info("DocLatinia antes de procesar solicitud CM: {}", docLatinia);
            HashMap<String, String> tags = new HashMap<>();
            JSONObject jsonResponseSolicitud = procesarSolicitudCM();
            cartaSolicitud = jsonResponseSolicitud.get(CARTADOCU).toString().trim().getBytes();
            tagSolicitud = jsonResponseSolicitud.get("tagSolicitud").toString().trim();
            tagSoliCopi = jsonResponseSolicitud.get("tagSoliCopi").toString().trim();
            codigoResponseSoli = jsonResponseSolicitud.get(CODIGO).toString().trim();

            log.info("log despues de procesar solicitud CM");

            JSONObject jsonResponseContrato = procesarContratoCM();
            cartaContratoTDD = jsonResponseContrato.get(CARTADOCU).toString().trim().getBytes();
            tagContrato = jsonResponseContrato.get("tagContrato").toString().trim();
            tagContraCopi = jsonResponseContrato.get("tagContraCopi").toString().trim();
            codigoResponseContra = jsonResponseContrato.get(CODIGO).toString().trim();

            JSONObject jsonResponseTerminos = procesarTerminosCM();
            terminosTDD = jsonResponseTerminos.get(CARTADOCU).toString().trim().getBytes();
            tagTcOri = jsonResponseTerminos.get("tagTcOri").toString().trim();
            tagTcCopi = jsonResponseTerminos.get("tagTcCopi").toString().trim();
            codigoResponseTermin = jsonResponseTerminos.get(CODIGO).toString().trim();

            if (flagContratoMarco.equalsIgnoreCase("S")) {
                log.info("Generando Contrato Marco CM");
                JSONObject jsonResponseContratoMarco = procesarContratoMarcoCM();
                cartaContratoMarco = jsonResponseContratoMarco.get(CARTADOCU).toString().trim().getBytes();
                tagCmOri = jsonResponseContratoMarco.get("tagCmOri").toString().trim();
                tagCmCopi = jsonResponseContratoMarco.get("tagCmCopi").toString().trim();
                codigoResponseCM = jsonResponseContratoMarco.get(CODIGO).toString().trim();
                if (!codigoResponseCM.equalsIgnoreCase(NOGENDOCU)) {
                    docLatinia.put("cartaCM", cartaContratoMarco);
                    tags.put(CMORI, tagCmOri);
                    tags.put(CMCOPI, tagCmCopi);
                } else {
                    armarRespuestaError(intento1);
                    return;
                }
            } else {
                tags.put(CMORI, "0");
                tags.put(CMCOPI, "0");
            }
            if (!codigoResponseSoli.equalsIgnoreCase(NOGENDOCU) && !codigoResponseContra.equalsIgnoreCase(NOGENDOCU)
                    && !codigoResponseTermin.equalsIgnoreCase(NOGENDOCU)) {

                docLatinia.put("CartaSolicitud", cartaSolicitud);
                tags.put(SOLIORI, tagSolicitud);
                tags.put(SOLICOPI, tagSoliCopi);
                docLatinia.put("CartaContrato", cartaContratoTDD);
                tags.put(CONTRATOORI, tagContrato);
                tags.put(CONTRATOCOPI, tagContraCopi);
                docLatinia.put("cartaTyC", terminosTDD);
                log.info("categoriaTDD para Latinia: {}", categoriaTDD);
                tags.put(TERMIORI, tagTcOri);
                tags.put(TERMICOPI, tagTcCopi);
                enviarCorreo();
                log.info(TAGLATI, tagLatinia);
                armarRespuesta8Documentos(tags, intento1);
            } else {
                log.info("Error en la generacion de uno o mas documentos TDD");
                armarRespuestaError(intento1);
            }
            log.info("Proceso de emision de documentos TDD finalizado exitosamente");
        } catch (Exception e) {
            log.error("Error en procesarEmision: {}", e.getMessage());
            int intento1 = Integer.parseInt(intento);
            armarRespuestaError(intento1);
        }

	}

	public String obtenerJaspers(String documento) throws URISyntaxException {
		return new File(EscuchadorBean.class.getProtectionDomain().getCodeSource().getLocation().toURI())
				.getParent().concat(File.separator).concat(documento).concat(".jasper");
	}

	public String obtenerJrxml(String documento) throws URISyntaxException {
		return new File(EscuchadorBean.class.getProtectionDomain().getCodeSource().getLocation().toURI())
				.getParent().concat(File.separator).concat(documento).concat(".jrxml");
	}

	public void armarRespuestaError(int intento1) {
		contenido2 = contenido.substring(0, contenido.length() - 20);

		contenido2 = contenido2 + "!" + intento1 + "!" + "1" + "!" + "1" + "!" + "1" + "!" + "1" + "!" + "1" + "!" + "1"
				+ "!" + "1" + "!" + "1" + "!" + "1";
		tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORGENDOCU, ' ', 100) + contenido2;
		log.info(tramaResponse);
	}

	public void armarRespuestaError2Docs(int intento1) {
		contenido2 = contenido.substring(0, contenido.length() - 8);

		contenido2 = contenido2 + "!" + intento1 + "!" + "1" + "!" + "1" + "!" + "1";
		tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORGENDOCU, ' ', 100) + contenido2;
		log.info(tramaResponse);
	}

	public void enviarCorreo() {
		int intento1 = Integer.parseInt(intento);
		if ((intento1 == 0 && flagLatinia.equalsIgnoreCase("0"))
				|| (intento1 > 0 && flagLatinia.equalsIgnoreCase("1"))) {
			// Usar DocumentContext para envio thread-safe a Latinia
			DocumentContext ctx = crearDocumentContext();
			tagLatinia = GenerarDocumento.enviarLatiniaV2(ctx);
		}
	}

	/**
	 * Crea un DocumentContext a partir de los datos actuales de docLatinia.
	 * Este metodo garantiza thread-safety al crear una instancia local por transaccion.
	 */
	private DocumentContext crearDocumentContext() {
		DocumentContext ctx = new DocumentContext();

		// Cargar cartas
		ctx.setCartaSolicitud((byte[]) docLatinia.get("CartaSolicitud"));
		ctx.setCartaContrato((byte[]) docLatinia.get("CartaContrato"));
		ctx.setCartaTyC((byte[]) docLatinia.get("cartaTyC"));
		ctx.setCartaCM((byte[]) docLatinia.get("cartaCM"));
		ctx.setCartaCancelacion((byte[]) docLatinia.get(CARTACANCELACION));
		ctx.setCartaRenovacion((byte[]) docLatinia.get(CARTARENOVACION));
		ctx.setCartaDesbloqueo((byte[]) docLatinia.get("CartaDesbloqueo"));

		// Cargar datos del cliente
		Object telefono = docLatinia.get("telefono");
		ctx.setTelefono(telefono != null ? telefono.toString() : "");

		Object nombreCliente = docLatinia.get(NOMBRECLIENTE);
		ctx.setNombreCliente(nombreCliente != null ? nombreCliente.toString() : "");

		Object categoria = docLatinia.get("categoriaTDD");
		ctx.setCategoriaTDD(categoria != null ? categoria.toString() : "");

		Object correo = docLatinia.get("correoCliente");
		ctx.setCorreoCliente(correo != null ? correo.toString() : "");

		Object card = docLatinia.get("cardLast4");
		ctx.setCardLast4(card != null ? card.toString() : "");

		log.info("DocumentContext creado para envio a Latinia: {}", ctx);
		return ctx;
	}

	public void armarRespuesta2Documentos(String tagOri, String tagCopi, int intento1) {

		contenido2 = contenido.substring(0, contenido.length() - 8);
		contenido2 = contenido2 + "!" + intento1 + "!" + tagOri + "!" + tagCopi + "!" + tagLatinia;
		if (tagLatinia.equals("0")) {
			if (tagOri.equals("1") || tagCopi.equals("1")) {
				tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORCARDOCUCM, ' ', 100) + contenido2;
			} else {
				tramaResponse = intento1 + COD00000 + Utils.completeRightWith(EXITO, ' ', 100) + contenido2;
			}
		} else {
			if (tagOri.equals("1") || tagCopi.equals("1")) {
				tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORCARDOCUCMLATI, ' ', 100)
						+ contenido2;
			} else {
				tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORCARDOCULATI, ' ', 100) + contenido2;
			}
		}
	}

	public void armarRespuesta8Documentos(Map<String, String> tagsDocumentos, int intento1) {
		tagSolicitud = tagsDocumentos.get(SOLIORI);
		tagSoliCopi = tagsDocumentos.get(SOLICOPI);
		tagContrato = tagsDocumentos.get(CONTRATOORI);
		tagContraCopi = tagsDocumentos.get(CONTRATOCOPI);
		tagTcOri = tagsDocumentos.get(TERMIORI);
		tagTcCopi = tagsDocumentos.get(TERMICOPI);
		tagCmOri = tagsDocumentos.get(CMORI);
		tagCmCopi = tagsDocumentos.get(CMCOPI);

		contenido2 = contenido.substring(0, contenido.length() - 20);

		contenido2 = contenido2 + "!" + intento1 + "!" + tagsDocumentos.get(SOLIORI) + "!"
				+ tagsDocumentos.get(SOLICOPI) + "!" + tagsDocumentos.get(CONTRATOORI) + "!"
				+ tagsDocumentos.get(CONTRATOCOPI) + "!" + tagsDocumentos.get(TERMIORI) + "!"
				+ tagsDocumentos.get(TERMICOPI) + "!" + tagsDocumentos.get(CMORI) + "!" + tagsDocumentos.get(CMCOPI)
				+ "!" + tagLatinia;

		if (tagLatinia.equals("0")) {
			if (tagSolicitud.equals("1") || tagSoliCopi.equals("1") || tagContrato.equals("1")
					|| tagContraCopi.equals("1") || tagTcOri.equals("1") || tagTcCopi.equals("1")
					|| tagCmOri.equals("1") || tagCmCopi.equals("1")) {
				tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORCARDOCUCM, ' ', 100) + contenido2;
			} else {
				tramaResponse = intento1 + COD00000 + Utils.completeRightWith(EXITO, ' ', 100) + contenido2;
			}
		} else {
			if (tagSolicitud.equals("1") || tagSoliCopi.equals("1") || tagContrato.equals("1")
					|| tagContraCopi.equals("1") || tagTcOri.equals("1") || tagTcCopi.equals("1")
					|| tagCmOri.equals("1") || tagCmCopi.equals("1")) {
				tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORCARDOCUCMLATI, ' ', 100)
						+ contenido2;
			} else {
				tramaResponse = intento1 + COD00001 + Utils.completeRightWith(ERRORCARDOCULATI, ' ', 100) + contenido2;
			}
		}
		log.info(tramaResponse);
	}

	public void procesarDocumentos(int numeroIntento, String indicador) throws URISyntaxException {

		// Verificando que sea carta de desbloqueo
		if (indicador.equalsIgnoreCase("D")) {
			if (numeroIntento < 3) {
				log.info("---------- INICIO DE GENERACION DOCUMENTO DE DESBLOQUEO TDD DIGITAL ----------");
				procesarDesbloqueo();
			} else {
				log.info(NUMMAXREINTENTOLOG);
				numeroIntento++;
				tramaResponse = numeroIntento + COD00001 + Utils.completeRightWith(NUMMAXREINTENTO, ' ', 100)
						+ contenido;
			}
		}

		// Verificando que sea contrato de cancelacion
		else if (indicador.equalsIgnoreCase("C")) {
			if (numeroIntento < 3) {
				log.info("---------- INICIO DE GENERACION DOCUMENTO DE CANCELACION TDD DIGITAL ----------");
				procesarCancelacion();
			} else {
				log.info(NUMMAXREINTENTOLOG);
				numeroIntento++;
				tramaResponse = numeroIntento + COD00001 + Utils.completeRightWith(NUMMAXREINTENTO, ' ', 100)
						+ contenido;
			}
		} else if (!indicador.equalsIgnoreCase("C") && numeroIntento < 3) {
			log.info("CONTRATO MARCO ---> {}", flagContratoMarco);

			procesarEmision();
		} else {
			log.info(NUMMAXREINTENTOLOG);
			numeroIntento++;
			tramaResponse = numeroIntento + COD00001 + Utils.completeRightWith(NUMMAXREINTENTO, ' ', 100) + contenido;
		}
	}
	private int obtenerPuertoRespuestaMQ2(String[] propiedadesMQ) {
		int qPort;
		try {
			qPort = Integer.parseInt(propiedadesMQ[2]);
		} catch (Exception e) {
			// Puerto por defecto
			qPort = 1414;
		}
		return qPort;
	}

	public class RespuestaMQException extends Exception {
		public RespuestaMQException(String message) {
			super(message);
		}

		public RespuestaMQException(String message, Throwable cause) {
			super(message, cause);
		}
	}

	public int enviarRespuestaMQ1(String xml, byte[] correlation, String destino) throws IOException {
		xml = new String(xml.getBytes(), StandardCharsets.UTF_8);
		String qHost = null;
		int qPort = 0;
		String qChannel = null;
		String qManager = null;
		String qName = null;
		int error = 0;
		String[] propiedadesMQ = this.obtenerPropiedadesServicios("configuracionRespuestaTransformador");

		if (propiedadesMQ != null && propiedadesMQ.length > 0) {
			try {
				qHost = propiedadesMQ[0];
				qManager = propiedadesMQ[1];

				qPort = obtenerPuertoRespuestaMQ2(propiedadesMQ);

				qChannel = propiedadesMQ[3];
				if (destino != null && destino.isEmpty()) {
					log.info(">> EscuchadorBean, enviarRespuestaMQ():Se asigna nombre de la cola: {}", destino);
					qName = destino;
				} else {
					log.info(">> EscuchadorBean, enviarRespuestaMQ():Nombre de cola null se asigna el por defecto:");
					qName = propiedadesMQ[4];
				}
			} catch (Exception var48) {
				error = 99;
			}
		} else {
			error = 99;
		}

		// Adicionando valores de respuesta a HashMap
		erroresMQ.put("xml", xml);
		erroresMQ.put("qHost", qHost);
		erroresMQ.put("qChannel", qChannel);
		erroresMQ.put("qManager", qManager);
		erroresMQ.put("qName", qName);

		error = manejorErrorMQ(erroresMQ, correlation, qPort, error);

		log.info(ENVIRESMQRET, error);
		return error;
	}

	@SuppressWarnings("unchecked")
	private static int manejorErrorMQ(Map<String, Object> erroresMQ, byte[] correlation, int qPort, int error) {

		String xml = erroresMQ.get("xml").toString();
		String qHost = erroresMQ.get("qHost").toString();
		String qChannel = erroresMQ.get("qChannel").toString();
		String qManager = erroresMQ.get("qManager").toString();
		String qName = erroresMQ.get("qName").toString();

		if (error == 0) {
			log.info(ENVIRESMQINT);
			MQQueueManager qMgr = null;
			MQQueue queue = null;
			Object respQueue = null;

			try {
				MQEnvironment.hostname = qHost;
				MQEnvironment.port = qPort;
				MQEnvironment.channel = qChannel;
				MQEnvironment.properties.put("transport", "MQSeries");
				qMgr = new MQQueueManager(qManager);
				int openOptions = 8208;
				queue = qMgr.accessQueue(qName, openOptions, (String) null, (String) null, (String) null);
				MQPutMessageOptions pmo = new MQPutMessageOptions();
				pmo.options += 64;
				pmo.options += 2;
				MQMessage outMsg = new MQMessage();
				outMsg.format = "MQSTR   ";
				outMsg.messageFlags = 1;
				outMsg.writeString(xml);
				outMsg.correlationId = correlation;
				outMsg.expiry = 300000;
				queue.put(outMsg, pmo);
				qMgr.commit();
				error = -1;
				log.info(ENVIRESMQ);
			} catch (MQException var45) {
				if (var45.completionCode != 2) {
					log.info(MQERROR, var45.completionCode, var45.reasonCode);
					++error;
				}
			} catch (Exception var46) {
				log.info(ERRORMQ, var46.toString());
				++error;
			} finally {
				manejoErroresEnvioRespuestaMQ1(qMgr, queue, respQueue);

			}
		}
		return error;
	}

	private static void manejoErroresEnvioRespuestaMQ1(MQQueueManager qMgr, MQQueue queue, Object respQueue) {
		try {
			if (queue != null) {
				queue.close();
			}
		} catch (Exception var43) {
			log.info(ERRORMQ, var43.toString());
		}

		try {
			if (respQueue != null) {
				((MQQueue) respQueue).close();
			}
		} catch (Exception var42) {
			log.info(ERRORMQ, var42.toString());
		}

		try {
			if (qMgr != null) {
				qMgr.disconnect();
			}
		} catch (Exception var41) {
			log.info(ERRORMQ, var41.toString());
		}

		try {
			if (qMgr != null) {
				qMgr.close();
			}
		} catch (Exception var40) {
			log.info(ERRORMQ, var40.toString());
		}
	}

	protected String[] obtenerPropiedadesServicios(String llavePropiedad) throws IOException {
		InputStream inputStream = null;
		String[] propiedades = null;

		inputStream = new FileInputStream("/home/plataforma/conectores/configuracionWSDB.properties");

		try {
			Properties properties = new Properties();
			properties.load(inputStream);
			String sWebServiceDbConfig = properties.getProperty(llavePropiedad);
			StringTokenizer tokens = new StringTokenizer(sWebServiceDbConfig, "|");
			int i = 0;

			for (propiedades = new String[tokens.countTokens()]; tokens.hasMoreTokens(); ++i) {
				String token = tokens.nextToken();
				propiedades[i] = token;
				log.info(token);
			}
		} catch (Exception var16) {
			log.info(var16.toString());
			throw var16;
		} finally {
			inputStream.close();
		}

		return propiedades;
	}

	public void ejbRemove() {
		// document why this method is empty
	}

	public static byte[] hexStringToByteArray(String s) {
		int len = s.length();
		byte[] data = new byte[len / 2];

		for (int i = 0; i < len; i += 2) {
			data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4) + Character.digit(s.charAt(i + 1), 16));
		}

		return data;
	}
}