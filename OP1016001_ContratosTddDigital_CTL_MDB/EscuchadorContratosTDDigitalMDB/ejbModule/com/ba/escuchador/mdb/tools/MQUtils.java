package com.ba.escuchador.mdb.tools;

import javax.jms.Queue;
import javax.jms.QueueConnection;
import javax.jms.QueueConnectionFactory;
import javax.jms.QueueSender;
import javax.jms.QueueSession;
import javax.jms.TextMessage;
import javax.naming.InitialContext;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.ibm.mq.MQC;
import com.ibm.mq.MQEnvironment;
import com.ibm.mq.MQException;
import com.ibm.mq.MQGetMessageOptions;
import com.ibm.mq.MQMessage;
import com.ibm.mq.MQPutMessageOptions;
import com.ibm.mq.MQQueue;
import com.ibm.mq.MQQueueManager;

public class MQUtils {

	private static Logger log = LogManager.getLogger(MQUtils.class);

	@SuppressWarnings("deprecation")
	public static byte[] sendMQ(String host, String channel, String mqManager, int port, String cola, String mensaje,
			byte[] correlationId) throws MQException {
	log.info("host :{}, channel :{}, mqManager :{}, port :{},cola :{},mensaje :{},correlationId :{}",host,channel,mqManager,port,cola,mensaje,correlationId);
		MQQueue queue = null;
		MQQueueManager queueManager = null;
		MQMessage outMsg = null;
		byte[] resultado = null;

		try {
			MQEnvironment.hostname = host;
			MQEnvironment.channel = channel;
			MQEnvironment.port = port;
			queueManager = new MQQueueManager(mqManager);
			queue = queueManager.accessQueue(cola, MQC.MQOO_FAIL_IF_QUIESCING | MQC.MQOO_OUTPUT, null, null, null);
			outMsg = new MQMessage();
			outMsg.format = MQC.MQFMT_STRING;
			outMsg.messageFlags = MQC.MQMT_REQUEST;

			if (correlationId != null) {
				outMsg.correlationId = correlationId;
				outMsg.messageId = correlationId;
			}

			outMsg.writeString(mensaje);

			MQPutMessageOptions pmo = new MQPutMessageOptions();
			pmo.options = MQC.MQPMO_NEW_MSG_ID;
			pmo.options += MQC.MQPMO_SYNCPOINT;
			log.info("outMsg :{}", outMsg);
			log.info("pmo :{}", pmo);
			queue.put(outMsg, pmo);
			queueManager.commit();

		} catch (MQException ex) {
			ex.printStackTrace();
			log.info("sendMQ MQException: {}", ex.toString());
		} catch (Exception e) {
			e.printStackTrace();
			log.info("sendMQ Exception {}: ", e.toString());
		} finally {
			cierreConexion(queue, "sendMQ queue Exception {}", queueManager, "sendMQ queueManager desconectando Exception {}", "sendMQ queue cerrando Exception {}");
		}
		resultado = correlationId;
		if (resultado == null) {
			resultado = outMsg.messageId;
		}

		return resultado;
	}

	public static void sendRsp(String xml, String correlationID){
		QueueConnection connect = null;
		QueueSession    session = null;
		QueueSender     sender  = null;
         
		try {
			InitialContext         jndiContext = new InitialContext();
			QueueConnectionFactory factory     = (QueueConnectionFactory) jndiContext.lookup("jms/OmniAgenciasMQListenerPort");
			Queue                  queue       = (Queue) jndiContext.lookup("jms/OmniagenciasQueueRSP");
			
			log.info("Dentro del SendMQ...Broker10 v 1.1....");
			
			connect = factory.createQueueConnection();
			session = connect.createQueueSession(true, 0);
			sender  = session.createSender(queue);

			TextMessage textMsg = session.createTextMessage();
			textMsg.setText(xml);
			textMsg.setJMSCorrelationID(correlationID);

			sender.send(textMsg);
			log.info("Se ha Envio Response al Broker....10.....");
		} catch(Exception e) {
			e.printStackTrace();
		} finally {
			try {
				if(sender  != null){sender.close();}
				if(session != null){session.close();}
				if(connect != null){connect.close();}
			} catch(Exception e){
				e.printStackTrace();
			}
		}
	}

	@SuppressWarnings("deprecation")
	public static String readMQwithException(String host, String channel, String mqManager, int port, String cola,
			byte[] correlationId, int timeOut) throws MQException {
		String resultado = null;
		MQQueue queue = null;
		MQQueueManager queueManager = null;
	log.info("host :{}, channel :{}, mqManager :{}, port :{},cola :{},correlationId :{}",host,channel,mqManager,port,cola,correlationId);

		try {

			MQEnvironment.hostname = host;
			MQEnvironment.channel = channel;
			MQEnvironment.port = port;

			queueManager = new MQQueueManager(mqManager);
			log.info("Antes de queue");
			queue = queueManager.accessQueue(cola,
					MQC.MQOO_INPUT_AS_Q_DEF | MQC.MQOO_FAIL_IF_QUIESCING | MQC.MQOO_OUTPUT, null, null, null);
						log.info("Despues de queue");
			MQMessage inMsg = new MQMessage();

			inMsg.format = MQC.MQFMT_STRING;
			inMsg.messageFlags = MQC.MQMT_REQUEST;

			if (correlationId != null) {
				inMsg.correlationId = correlationId;
			}

			MQGetMessageOptions mqOpcion = new MQGetMessageOptions();
			mqOpcion.matchOptions = MQC.MQMO_MATCH_CORREL_ID;
			mqOpcion.waitInterval = timeOut;
			mqOpcion.options += MQC.MQGMO_SYNCPOINT;
			mqOpcion.options += MQC.MQGMO_WAIT;

			log.info("Antes de queue.get");
			queue.get(inMsg, mqOpcion);
			log.info("Despues de queue.get");

			resultado = inMsg.readString(inMsg.getDataLength());
			log.info("resultado : {} " ,resultado);
			queueManager.disconnect();
		} catch (MQException ex) {
			log.info("Error readMQwithException MQException: {}", ex.toString());
			throw (ex);
		} catch (Exception e) {
			log.info("Error readMQwithException Exception: {}", e.toString());
		} finally {
			cierreConexion(queue, "Error readMQwithException cerrar queue Exception: {}", queueManager, "Error readMQwithException desconectar queueManager Exception: {}", "Error readMQwithException cerrar queueManager Exception: {}");
		}
		return resultado;
	}

	private static void cierreConexion(MQQueue queue, String message, MQQueueManager queueManager, String message1, String message2) {
		try {
			if (queue != null)
				queue.close();
		} catch (Exception e) {
			log.info(message, e.toString());
		}
		try {
			if (queueManager != null)
				queueManager.disconnect();
		} catch (Exception e) {
			log.info(message1, e.toString());
		}
		try {
			if (queueManager != null)
				queueManager.close();
		} catch (Exception e) {
			log.info(message2, e.toString());
		}
	}

	private MQUtils() {
	}
}
