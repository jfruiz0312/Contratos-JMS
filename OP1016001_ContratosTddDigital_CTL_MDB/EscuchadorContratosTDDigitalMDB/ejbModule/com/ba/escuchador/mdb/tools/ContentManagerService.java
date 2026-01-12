package com.ba.escuchador.mdb.tools;

import java.util.Hashtable;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.ba.escuchador.mdb.util.Configuracion;
import com.ba.escuchador.mdb.util.Constantes;

import com.ibm.mq.MQC;
import com.ibm.mq.MQGetMessageOptions;
import com.ibm.mq.MQMessage;
import com.ibm.mq.MQPutMessageOptions;
import com.ibm.mq.MQQueue;
import com.ibm.mq.MQQueueManager;
import com.ibm.mq.constants.CMQC;

public class ContentManagerService {

	private static Logger logger = LogManager.getLogger(ContentManagerService.class);

	// Queue connection
	private static String mqHost = Configuracion.getParametro(Constantes.BROKER_HOST_CORE);
	
	private static String mqChannel = Configuracion.getParametro(Constantes.BROKER_CANAL_CORE);
	private static String mqManager = Configuracion.getParametro(Constantes.BROKER_MANAGER_CORE);
	private static String mqContentManagerQueueRequest = Configuracion.getParametro(Constantes.BROKER_REQ_CORE);
	private static String mqContentManagerQueueResponse = Configuracion.getParametro(Constantes.BROKER_RES_CORE);
	private static int mqPort = Integer.parseInt(Configuracion.getParametro(Constantes.BROKER_PUERTO_CORE));

	@SuppressWarnings("deprecation")
	public static byte[] sendToContentManagerMQ(String message) {
		
		logger.info("Valor de mqChannel: {}", mqChannel);
		logger.info("Valor de mqManager: {}", mqManager);
		logger.info("Valor de mqContentManagerQueueRequest: {}", mqContentManagerQueueRequest);
		logger.info("Valor de mqContentManagerQueueResponse: {}", mqContentManagerQueueResponse);
		logger.info("Valor de mqPort: {}", mqPort);
		
		logger.info(">> Start sendToContentManagerMQ method <<");

		MQQueue queue = null;
		MQQueueManager queueManager = null;
		MQMessage outMsg = null;
		byte[] resultado = null;

		try {
			logger.info("Log de rastreo 1");			
			@SuppressWarnings("java:S1149") // SonarQube: uso justificado de Hashtable
			Hashtable<String, Object> properties = new Hashtable<>();
			logger.info("Log de rastreo 2");
			properties.put(CMQC.HOST_NAME_PROPERTY, mqHost);
			logger.info("Log de rastreo 3");
			properties.put(CMQC.CHANNEL_PROPERTY, mqChannel);
			logger.info("Log de rastreo 4");
			properties.put(CMQC.PORT_PROPERTY, mqPort);
			logger.info("Log de rastreo 5");
			
			queueManager = new MQQueueManager(mqManager, properties);
			logger.info("Log de rastreo 6");

			queue = queueManager.accessQueue(
					mqContentManagerQueueRequest,
					MQC.MQOO_FAIL_IF_QUIESCING | MQC.MQOO_OUTPUT);
			logger.info("Log de rastreo 7");

			outMsg = new MQMessage();
			outMsg.format = MQC.MQFMT_STRING;
			outMsg.messageFlags = MQC.MQMT_REQUEST;
			outMsg.writeString(message);

			MQPutMessageOptions pmo = new MQPutMessageOptions();
			pmo.options = MQC.MQPMO_SYNCPOINT;

			// Enviar el mensaje
			queue.put(outMsg, pmo);
			queueManager.commit();

			// Obtener el messageId generado por MQ y usarlo como correlationId
			resultado = outMsg.messageId;
			if (resultado != null) {
				logger.info("correlationID generado: {}", resultado);
			} else {
				logger.warn("correlationID es null, no se pudo generar correctamente.");
			}
			logger.info(">> Documento enviado a ContentManager MQ <<");

			return resultado;

		} catch (Exception e) {
			logger.error("Error al enviar mensaje a MQ", e);
			return new byte[0];

		} finally {
			cierreConexion(
					queue,
					"Error al cerrar la cola en sendToContentManagerMQ: {}",
					queueManager,
					"Error al desconectar el queueManager en sendToContentManagerMQ: {}",
					"Error general en cierre de sendToContentManagerMQ: {}");
		}
	}

	@SuppressWarnings("deprecation")
	public static String readMQResponseContentManager(byte[] correlationID) {

		String resultado = null;
		MQQueue queue = null;
		MQQueueManager queueManager = null;

		try {
			@SuppressWarnings("java:S1149") // SonarQube: uso justificado de Hashtable
			Hashtable<String, Object> properties = new Hashtable<>();
			properties.put(CMQC.HOST_NAME_PROPERTY, mqHost);
			properties.put(CMQC.CHANNEL_PROPERTY, mqChannel);
			properties.put(CMQC.PORT_PROPERTY, mqPort);

			queueManager = new MQQueueManager(mqManager, properties);

			queue = queueManager.accessQueue(
					mqContentManagerQueueResponse,
					MQC.MQOO_INPUT_AS_Q_DEF | MQC.MQOO_FAIL_IF_QUIESCING,
					null, null, null);

			MQMessage inMsg = new MQMessage();
			MQGetMessageOptions mqOpcion = new MQGetMessageOptions();
			mqOpcion.waitInterval = 15000;
			mqOpcion.options = MQC.MQGMO_WAIT;

			inMsg.format = MQC.MQFMT_STRING;

			if (correlationID != null) {
				mqOpcion.matchOptions = MQC.MQMO_MATCH_CORREL_ID;
				inMsg.correlationId = correlationID;
			} else {
				mqOpcion.matchOptions = MQC.MQMO_NONE;
				logger.warn("No se proporcionó correlationID, se leerá cualquier mensaje disponible.");
			}

			queue.get(inMsg, mqOpcion);

			if (CMQC.MQFMT_STRING.equals(inMsg.format)) {
				resultado = inMsg.readString(inMsg.getDataLength());
				logger.info("Mensaje leído correctamente: {}", resultado);
			} else {
				logger.warn("Mensaje recibido no es texto. Formato: {}", inMsg.format);
			}

		} catch (Exception e) {
			logger.error("Error al leer mensaje de MQ", e);
			return null;

		} finally {
			cierreConexion(
					queue,
					"Error al cerrar la cola en readMQResponseContentManager: {}",
					queueManager,
					"Error al desconectar el queueManager en readMQResponseContentManager: {}",
					"Error general en cierre de readMQResponseContentManager: {}");
		}

		return resultado;
	}

	private static void cierreConexion(MQQueue queue, String message, MQQueueManager queueManager, String message1,
			String message2) {
		try {
			if (queue != null)
				queue.close();
		} catch (Exception e) {
			logger.info(message, e.toString());
		}
		try {
			if (queueManager != null)
				queueManager.disconnect();
		} catch (Exception e) {
			logger.info(message1, e.toString());
		}
		try {
			if (queueManager != null)
				queueManager.close();
		} catch (Exception e) {
			logger.info(message2, e.toString());
		}
	}

	private ContentManagerService() {
	}

}
