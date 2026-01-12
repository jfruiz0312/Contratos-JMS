package com.ba.escuchador.mdb.util;

import java.util.Collection;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.latinia.limsp.util.message.client.FormatterFactory;
import com.latinia.limsp.util.message.client.FormatterMessage;
import com.latinia.limsp.util.message.client.MsgTemplateParams;

public class EnviosLatinia {

	private static final Logger log = LogManager.getLogger(EnviosLatinia.class);

	public static final String PDFSOLI = "pdfSolicitud";
	public static final String PDFCONTRA = "pdfContrato";
	public static final String PDFTYC = "pdfTyC";
	public static final String PDFCM = "pdfCM";
	public static final String PDFCC = "pdfCC";
	public static final String PDFCR = "pdfCR";
	public static final String PDFCD = "pdfCD";
	public static final String REFTEMPLATE = "refTemplate";

    /**
     * Envía un mensaje SMS utilizando los parámetros proporcionados.
     *
     * <p>Este método compone un mensaje utilizando los datos de entrada y agrega
     * el número de teléfono del destinatario como dirección genérica. Finalmente,
     * devuelve el mensaje compuesto como una cadena.</p>
     *
     * @param loginEnterprise Identificador de la empresa que envía el mensaje.
     * @param refContract     Contrato de referencia asociado al mensaje.
     * @param refTemplate     Plantilla de referencia para el contenido del mensaje (puede ser nula).
     * @param telefono        Número de teléfono del destinatario.
     * @param mapParams       Mapa de parámetros que se incluirán en la plantilla del mensaje.
     * @return String Representación en cadena del mensaje compuesto.
     * @throws MessageCompositionException Si ocurre un error durante la composición del mensaje.
     */
    public String sendMsn(String loginEnterprise, String refContract, String refTemplate, String telefono,
			Map<String, String> mapParams) throws MessageCompositionException {
		FormatterMessage msgFormatter = composeMessage(refContract, refTemplate, mapParams, loginEnterprise);
		msgFormatter.addAddressGeneric("to", FormatterMessage.ADDRESS_CLASS_PHONE, telefono);
		return msgFormatter.toString();
	}

    /**
     * Envía un mensaje por correo electrónico utilizando los parámetros y datos proporcionados.
     *
     * <p>Este método compone un mensaje utilizando los datos de entrada, agrega direcciones y contenido
     * asociado a archivos PDF si están disponibles, y finalmente devuelve el mensaje como una cadena.</p>
     *
     * @param mapParams        Mapa que contiene los parámetros de la plantilla del mensaje.
     * @param obtenerDatosEmail Mapa que contiene los datos del correo electrónico, como el contrato de referencia,
     *                          la plantilla de referencia, el correo electrónico del destinatario, etc.
     * @return String Representación en cadena del mensaje compuesto.
     * @throws MessageCompositionException Si ocurre un error durante la composición del mensaje.
     */
    public String sendMsgEMAIL(Map<String, String> mapParams, Map<String, String> obtenerDatosEmail)
            throws MessageCompositionException {

        Collection<String> documento = mapParams.values();
        log.info("Tipo de documento recibido mapParams: {}", documento);

        FormatterMessage msgFormatter = composeMessage(
                obtenerDatosEmail.get("refContract"),
                obtenerDatosEmail.get(REFTEMPLATE),
                mapParams,
                obtenerDatosEmail.get("loginEnterprise")
        );

        msgFormatter.addAddressGeneric("to", FormatterMessage.ADDRESS_CLASS_EMAIL, obtenerDatosEmail.get("email"));
        String mimetype = "application/pdf";
        String refTemplete = obtenerDatosEmail.get(REFTEMPLATE);
        log.info("refTemplate: {}", refTemplete);

        try {
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFSOLI, mimetype, "Carta-SolicitudTDebito.pdf");
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFCC, mimetype, "Carta-Cancelacion-TDD.pdf");
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFCR, mimetype, "Carta-Renovacion-TDD.pdf");
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFCONTRA, mimetype, "Carta-contratoTDebito.pdf");
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFTYC, mimetype, "Carta-Terminos-y-Condiciones.pdf");
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFCM, mimetype, "Carta-Contrato-Marco.pdf");
            agregarContenidoSiExiste(msgFormatter, obtenerDatosEmail, PDFCD, mimetype, "Comprobante-Desbloqueo-TDD.pdf");
        } catch (Exception e) {
            log.error("Error al agregar contenido al mensaje: {}", e.getMessage(), e);
        }

        return msgFormatter.toString();
    }

    /**
     * Agrega contenido a un mensaje si el contenido especificado existe.
     *
     * <p>Este método verifica si el contenido asociado a una clave específica
     * en el mapa `datosEmail` no es nulo ni está vacío. Si el contenido existe,
     * se agrega al objeto `msgFormatter` con el tipo MIME y el nombre de archivo proporcionados.</p>
     *
     * @param msgFormatter Objeto `FormatterMessage` al que se agregará el contenido.
     * @param datosEmail   Mapa que contiene los datos del correo electrónico, incluyendo el contenido PDF.
     * @param pdf          Clave en el mapa `datosEmail` que identifica el contenido PDF.
     * @param mimetype     Tipo MIME del contenido que se agregará.
     * @param nombrePdf    Nombre del archivo asociado al contenido PDF.
     */
	private void agregarContenidoSiExiste(FormatterMessage msgFormatter, Map<String, String> datosEmail, String pdf,
			String mimetype, String nombrePdf) {

		String cartaPdf = datosEmail.get(pdf);
		if (cartaPdf != null && !cartaPdf.trim().isEmpty()) {
			log.info("........ ENVIO LATINA {} NO NULA {} mimetype {}", pdf, cartaPdf, mimetype);
			msgFormatter.addContent(cartaPdf, mimetype, nombrePdf);
		} else {
			log.info("No se encontró cartaPdf para {}", nombrePdf);
		}
	}

    /**
     * Excepción personalizada para manejar errores durante la composición de mensajes.
     *
     * <p>Esta clase extiende la clase base `Exception` y proporciona dos constructores:
     * uno para aceptar un mensaje de error y otro para aceptar un mensaje de error
     * junto con una causa subyacente.</p>
     */
	@SuppressWarnings("serial")
	public static class MessageCompositionException extends Exception {
        /**
         * Constructor que crea una excepción con un mensaje de error específico.
         *
         * @param message Mensaje descriptivo del error.
         */
		public MessageCompositionException(String message) {
			super(message);
		}

        /**
         * Constructor que crea una excepción con un mensaje de error y una causa.
         *
         * @param message Mensaje descriptivo del error.
         * @param cause   Causa original de la excepción.
         */
		public MessageCompositionException(String message, Throwable cause) {
			super(message, cause);
		}
	}

    /**
     * Compone un mensaje utilizando los parámetros proporcionados.
     *
     * <p><strong>Pasos que realiza:</strong></p>
     * <ol>
     *   <li>Genera un ID único para el mensaje utilizando `FormatterFactory`.</li>
     *   <li>Crea un objeto `FormatterMessage` con el ID generado y otros datos iniciales.</li>
     *   <li>Establece el login de la empresa y el contrato de referencia.</li>
     *   <li>Si se proporciona una plantilla de referencia (`refTemplate`), la agrega al contenido del mensaje.</li>
     *   <li>Agrega los parámetros de la plantilla al mensaje utilizando un objeto `MsgTemplateParams`.</li>
     * </ol>
     *
     * @param refContract   Contrato de referencia asociado al mensaje.
     * @param refTemplate   Plantilla de referencia para el contenido del mensaje (puede ser nula).
     * @param mapParams     Mapa de parámetros que se incluirán en la plantilla del mensaje.
     * @param loginEnterprise Identificador de la empresa que envía el mensaje.
     * @return FormatterMessage Objeto que representa el mensaje compuesto.
     * @throws MessageCompositionException Si ocurre un error al componer el mensaje.
     */
	private FormatterMessage composeMessage(String refContract, String refTemplate, Map<String, String> mapParams,
			String loginEnterprise) throws MessageCompositionException {

		try {
			// Se construye el XML del mensaje con los Formatters
			String idMsg = FormatterFactory.createUniqueID(this); // Obtiene un ID unico de mensaje.
			FormatterMessage msg = FormatterFactory.newFormatterMessageOut("inot", "inot", idMsg,
					String.valueOf(System.currentTimeMillis()));
			// Se establece login de la empresa y contrato (servicio) a utilizar para el
			// envio.
			msg.setLoginEnterprise(loginEnterprise);
			msg.setRefContract(refContract);
			if (refTemplate != null) {
				msg.setContent("").setRefTemplate(refTemplate);
			}
			// Se establecen los parametros para la plantilla.
			MsgTemplateParams tmplParams = msg.addTemplateParams(null);
			for (Map.Entry<String, String> entry : mapParams.entrySet()) {
				String paramName = entry.getKey();
				String paramVal = entry.getValue();
				tmplParams.setParamValue(paramName, paramVal);
			}
			return msg;
		} catch (Exception e) {
			throw new MessageCompositionException("Error al componer el mensaje", e);
		}
	}

}
