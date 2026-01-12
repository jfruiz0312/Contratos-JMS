package com.ba.escuchador.mdb.util;

public class Constantes {
	
	public static final String HOMEPROPERTIES = "/home/tddDigital/tddDigital-config.properties";
	
	public static final String[] MES = { "ENERO", "FEBRERO", "MARZO", "ABRIL", "MAYO", "JUNIO", "JULIO", "AGOSTO",
			"SEPTIEMBRE", "OCTUBRE", "NOVIEMBRE", "DICIEMBRE" };
	
	// Variables para servicio resguardo en Content Manager
	public static final String IPUSUARIO = "0000000127.0.0.1";
	public static final String IDSERVICIO = "5315001"; // Resguardo en Content Manager
	public static final String AGENCIA = "037";
	public static final String USERDOMAIN = "ebanca";

	//........ CONFIGURACION MQ PARA CONTENT MANAGER
	public static final String BROKER_HOST_CORE                       = "omniagencias.host.core";
    public static final String BROKER_IP_CORE                         = "ommiagencias.ip.core";
    public static final String BROKER_MANAGER_CORE                    = "omniagencias.manager.core";
    public static final String BROKER_CANAL_CORE                      = "omniagencias.canal.core";
    public static final String BROKER_PUERTO_CORE                     = "omniagencias.puerto.core";
    public static final String BROKER_REQ_CORE                  	  = "omniagencias.colareq.core";
    public static final String BROKER_RES_CORE                   	  = "omniagencias.colarsp.core";
    
    //........ CONFIGURACION MQ PARA MDB TDD DIGITAL
    public static final String MDB_HOST_MQ		                      = "tdddigital.host.mq";
    public static final String MDB_IP_MQ                     		  = "tdddigital.ip.mq";
    public static final String MDB_MANAGER_MQ                		  = "tdddigital.manager.mq";
    public static final String MDB_CANAL_MQ                 		  = "tdddigital.canal.mq";
    public static final String MDB_PUERTO_MQ                		  = "tdddigital.puerto.mq";
    public static final String MDB_COLA_REQ              	  		  = "tdddigital.colareq";
    public static final String MDB_COLA_RSP                    		  = "tdddigital.colarsp";
    
   //........ CONFIGURACION LATINIA
    public static final String LATINIA_PLANTILLA_CANCELACION       	  = "tdddigital.ref.templatecancelacion";
    public static final String LATINIA_PLANTILLA_DESBLOQUEO       	  = "tdddigital.ref.templateactivacion";
    public static final String LATINIA_PLANTILLA_RENOVACION       	  = "tdddigital.ref.templaterenovacion";
    public static final String LATINIA_PLANTILLA        	          = "tdddigital.ref.template";
    public static final String LATINIA_CONTRATO                       = "tdddigital.ref.contract";
    public static final String LATINIA_REF_PRODUCT                	  = "tdddigital.ref.product";
    public static final String LATINIA_PSW_PRODUCT                    = "tdddigital.psw.product";
    public static final String LATINIA_COMPANY                 		  = "tdddigital.ref.company";
    public static final String LATINIA_URL_ADAPTOR              	  = "tdddigital.url.adaptor";
    public static final String LATINIA_URL_BINARY              	  	  = "tdddigital.url.binary";
    public static final String LATINIA_LOGIN_ENTERPRISE				  = "tdddigital.login.enterprise";
    
    //CONSTANTES DE GENERACION DOCUMENTOS
    public static final String ERRORSUBIRLATI = "Ocurrio un error al subir el documento a LATINIA {}";
    
    //CONSTANTES DE RESPUESTAS PARA LA GENERACION DE DOCUMENTOS
 	public static final String FALLOORI = "900008";
 	public static final String FALLOCOPI = "900009";
 	public static final String FALLOAMBOS = "900010";
 	public static final String NOFALLO = "900011";
 	public static final String NOGENDOCU = "900002";

    
    //CONSTANTES PROCESA SERVICIO
    public static final String PNUMTAR1 = "pNumTarjeta1";
	public static final String CODDOCUMENTO = "codDocumento";
	public static final String NOMDOCUMENTO = "nombreDocumento";
	public static final String CODIGO = "codigo";
	public static final String TERMINOSTDD = "TerminosTDD";
	public static final String TAGENTRADA = "*** TAGS DE ENTRADA ***";
	public static final String ENTRADATAG = "TAGENTRADA";

	public static final String FLAGSORI = "Flag Original: {}";
	public static final String FLAGSCOPI = "Flag Copia: {}";

	// VARIABLES ESTRUCTURA DE DOCUMENTOS
	public static final String CUSTODIAPR = "DOC_CUSTODIA_PR";
	public static final String DOCFORMALIZACION = "TDD_DOCFORMALIZACION";
	public static final String DOCSEGUIMIENTO = "TDD_DOCSEGUIMIENTO";
	public static final String CLIDOCCUSTODIA = "CLI_DOCCUSTODIA";
	public static final String DOCSOLICITUD = "TDD_DOCSOLICITUD";
    
    //........ RUTAS PARA JASPERS, PDF TEMPORALES.
    public static final String FTP_RUTA_JASPERS                       = "FTP.RUTA_JASPERS";
    public static final String FTP_RUTA_LOCAL                         = "FTP.RUTA_LOCAL";
    
    public static final String ENVIDOCLATI = "ENVIAR DOCUMENTOS A LATINIA: ";
	public static final String TAGLATI = "Tag Latinia - {}";
	public static final String ERRORCARDOCUCM = "Error al cargar algun documento en CM";
	public static final String ERRORCARDOCULATI = "Error al enviar documentos a Latinia";
	public static final String ERRORCARDOCUCMLATI = "Error al cargar algun documento en CM, Error al enviar documentos a Latinia";
	public static final String ERRORGENDOCU = "Error al generar un documento";
	public static final String NUMMAXREINTENTO = "Se alcanzo el numero maximo de reintentos";
	public static final String NUMMAXREINTENTOLOG = "********* SE ALCANZO EL NUMERO MAXIMO DE REINTENTOS *********";

	public static final String EXITO = "FINALIZADO EXITOSAMENTE";
	public static final String DESCRIPCION = "descripcion";
	public static final String CARTADOCU = "cartaDocu";
	public static final String OCUERROR = "Ocurrio error";
	public static final String MQERROR = "[ERROR-MQ]An MQ Error Occurred:Completion Code is :\t {} \n \n The Reason Code is :\t {}";
	public static final String MENSAJE1 = "  - {}";

	public static final String PNUMINTENTO = "pNumeroIntento";
	public static final String PCORREOCLIENTE = "pCorreoCliente";
	public static final String PNUMTAR = "pNumeroTarjeta";
	public static final String CODDOCU = "codDocumento";
	public static final String NOMDOCU = "nombreDocumento";
	public static final String PFLAGLATINIA = "pFlagLatinia";
	public static final String PNOMBRECLIENTE = "pNombreCliente";
	public static final String NOMBRECLIENTE = "NombreCliente";
	public static final String PCODPROD = "pCodprod";
	public static final String PTIPODOC = "pTipoDocumento";
	public static final String PNUMEROUNICO = "pNumeroUnico";

	public static final String COD00000 = "00000";
	public static final String COD00001 = "00001";
	public static final String COD000000 = "000000";
	public static final String COD900002 = "900002";

	public static final String ENVIRESMQRET = " >> EscuchadorBean, enviarRespuestaMQ(): se ha completado envio de respuesta por MQ con mensaje de retorno = {}";
	public static final String ENVIRESMQ = " >> EscuchadorBean, enviarRespuestaMQ(): se ha enviado respuesta por MQ ";
	public static final String ENVIRESMQINT = " >> EscuchadorBean, enviarRespuestaMQ(): se intenta enviar respuesta por MQ ";
	public static final String ERRORMQ = "[ERROR-MQ]: {}";

	public static final String CMORI = "cmOri";
	public static final String CMCOPI = "cmCopi";
	public static final String SOLIORI = "SoliOri";
	public static final String SOLICOPI = "SoliCopi";
	public static final String CONTRATOORI = "ContratoOri";
	public static final String CONTRATOCOPI = "ContratoCopi";
	public static final String TERMIORI = "termiOri";
	public static final String TERMICOPI = "termiCopi";

	public static final String CARTACANCELACION = "CartaCancelacion";
	public static final String CARTARENOVACION = "CartaRenovacion";
    
	public static final String COD0000000000000000 = "0000000000000000";
	public static final String TARJETITU = "TITULAR";
	public static final String TARJEADI = "ADICIONAL";

	public static final String FIRMADO = "FIRMADO_";
	public static final String COPIACLIENTE = "_Copia_Cliente.pdf";
	public static final String ERRORCOPIACLIENTE = "No se genero el PDF de copia firmada";
	
	public static final String AGENCIAID = "agencia";
	public static final String IPUSUARIOID = "ipUsuario";
	
	//Variables para estrucutra de documentos
	public static final String SOLICITUDTDD = "SolicitudTDD";
	public static final String CONTRATOTDD = "ContratoTDD";
	public static final String CONTRATOMARCOTDD = "ContratoMarco";
	public static final String CANCELACIONTDD = "CancelacionTDD";
	public static final String RENOVACIONTDD = "RenovacionTDD";

	
	public static final String ORIGINALDOC = "(ORIGINAL)";
	
	public static final String CARPETATEMPORALES = "/home/tddDigital/reportesLocales";
	
    private Constantes() {
    }
}
