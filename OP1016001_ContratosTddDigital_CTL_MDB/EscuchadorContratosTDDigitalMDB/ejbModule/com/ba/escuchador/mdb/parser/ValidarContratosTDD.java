package com.ba.escuchador.mdb.parser;

import static com.ba.escuchador.mdb.util.Constantes.MES;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.ba.escuchador.mdb.util.Utils;

public class ValidarContratosTDD {

    public static final Logger log = LogManager.getLogger(ValidarContratosTDD.class);

    private static final String LOG1 = "****************";

    public static boolean validarSolcitudTDD(String mensaje, Map<String,Object> solicitudTDD){
        String idDoc = null;
        try {
            String[] parametros = Utils.obtenerParametros(mensaje);
            log.info("Datos de entrada para contrato TDD {}", mensaje);
            String numeroUnico = parametros[1].trim();
            idDoc = "TD" + Utils.generarIdSolicitud().toUpperCase() + numeroUnico;
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd-MM-yyyy");
            String fecDocumento = dtf.format(LocalDateTime.now());

            solicitudTDD.put("pFlagContratoMarco",        parametros[32].trim());
            solicitudTDD.put("pIdTransaccion",            (Utils.removeChar(parametros[58], "0", true)));
            solicitudTDD.put("pNumeroSolicitud",          (Utils.removeChar(parametros[0], "0", true)));
            solicitudTDD.put("pNumeroUnico",              (Utils.removeChar(parametros[1], "0", true)));
            solicitudTDD.put("pNombreCliente",            (parametros[2].trim()));
            solicitudTDD.put("pTipoDocumento",   		  (parametros[3].trim()));
            solicitudTDD.put("pNumeroDocumento", 		  (parametros[4].trim()));
            solicitudTDD.put("pTipoMedioDePago",          (parametros[5].trim()));
            solicitudTDD.put("pNumeroCuenta",             (Utils.removeChar(parametros[6], "0", true)));
            solicitudTDD.put("pCategoriaTarjeta",         (parametros[8].trim()));
            //solicitudTDD.put("pNombreClienteEnTarjeta",   (parametros[9])); //SE COMENTA HASTA QUE SE MODIFIQUE SERVICIO PARA QUE REGISTRO EL NOMBRE CON ORDEN CORRECTO
            solicitudTDD.put("pNombreClienteEnTarjeta",   LOG1);
            solicitudTDD.put("pNumeroTarjeta",            (Utils.removeChar(parametros[10], "0", true)));
            solicitudTDD.put("pNombreDocumento",          (parametros[2].trim()));
            solicitudTDD.put("pFirmado",                  ("Y"));
            solicitudTDD.put("pTipoFirma",                (parametros[33].trim()));
            solicitudTDD.put("pUsuarioSistema",           ("BANCO"));
            solicitudTDD.put("pNombreApoderado",          (parametros[39].trim()));
            solicitudTDD.put("pNumeroDocumentoApoderado", (parametros[40].trim()));
            solicitudTDD.put("pCodprod",                  parametros[7]);
            solicitudTDD.put("pCorreoCliente",			   parametros[59].trim());

            //........ Datos de tarjetas adicionales
            solicitudTDD.put("pNumeroTarjetaAD1", LOG1);
            solicitudTDD.put("pNombreClienteAD1", LOG1);
            solicitudTDD.put("pNumeroDocumentoAD1", LOG1);
            solicitudTDD.put("pNumeroCuentaAD1", LOG1);
            solicitudTDD.put("pNombreClienteEnTarjetaAD1", LOG1);

            solicitudTDD.put("pNumeroTarjetaAD2", LOG1);
            solicitudTDD.put("pNombreClienteAD2", LOG1);
            solicitudTDD.put("pNumeroDocumentoAD2", LOG1);
            solicitudTDD.put("pNumeroCuentaAD2", LOG1);
            solicitudTDD.put("pNombreClienteEnTarjetaAD2", LOG1);

            solicitudTDD.put("pNumeroTarjetaAD3", LOG1);
            solicitudTDD.put("pNombreClienteAD3", LOG1);
            solicitudTDD.put("pNumeroDocumentoAD3", LOG1);
            solicitudTDD.put("pNumeroCuentaAD3", LOG1);
            solicitudTDD.put("pNombreClienteEnTarjetaAD3", LOG1);

            solicitudTDD.put("pNumeroTarjetaAD4", LOG1);
            solicitudTDD.put("pNombreClienteAD4", LOG1);
            solicitudTDD.put("pNumeroDocumentoAD4", LOG1);
            solicitudTDD.put("pNumeroCuentaAD4", LOG1);
            solicitudTDD.put("pNombreClienteEnTarjetaAD4", LOG1);

            solicitudTDD.put("pDireccionCliente", (parametros[46].trim()));
            solicitudTDD.put("pFechaFirma", (fecDocumento));
            solicitudTDD.put("pIddoc", (idDoc));
            solicitudTDD.put("pNombreAsesor", (parametros[36].trim()));
            solicitudTDD.put("pNumeroDocumentoAsesor", (""));
            solicitudTDD.put("pDireccionAgencia", (parametros[38].trim()));
            solicitudTDD.put("pDirApoderadoBanco", (parametros[41].trim()));
            solicitudTDD.put("Fyh", (parametros[35].trim()));
            solicitudTDD.put("pFecha", (parametros[35].trim()));

            solicitudTDD.put("pNumeroIntento",			parametros[60].trim());
            solicitudTDD.put("pFlagSoli",			   	parametros[61].trim());
            solicitudTDD.put("pFlagSoliCopia",			parametros[62].trim());
            solicitudTDD.put("pFlagContrato",			parametros[63].trim());
            solicitudTDD.put("pFlagContratoCopia",		parametros[64].trim());
            solicitudTDD.put("pFlagTerminos",			parametros[65].trim());
            solicitudTDD.put("pFlagTerminosCopia",		parametros[66].trim());
            solicitudTDD.put("pFlagMarco",			    parametros[67].trim());
            solicitudTDD.put("pFlagCopiaMarco",			parametros[68].trim());
            solicitudTDD.put("pFlagLatinia",			parametros[69].trim());

            Calendar calendario = Calendar.getInstance();

            idDoc = "TD" + Utils.generarIdSolicitud().toUpperCase() + numeroUnico;

            String pMembresiaTD = (Utils.getValorFromAs400(parametros[47].trim()==null?"0.00":parametros[47].trim(),2)).toString();
            String pMembresiaTDC = (Utils.getValorFromAs400(parametros[48].trim()==null?"0.00":parametros[48].trim(),2)).toString();
            String pMembresiaTDJ = (Utils.getValorFromAs400(parametros[49].trim()==null?"0.00":parametros[49].trim(),2)).toString();
            String pMembresiaTDO = (Utils.getValorFromAs400(parametros[50].trim()==null?"0.00":parametros[50].trim(),2)).toString();
            String pMembresiaTDP = (Utils.getValorFromAs400(parametros[51].trim()==null?"0.00":parametros[51].trim(),2)).toString();
            String pMembresiaTDPF = (Utils.getValorFromAs400(parametros[52].trim()==null?"0.00":parametros[52].trim(),2)).toString();

            String pComisionLocal = (Utils.getValorFromAs400(parametros[53].trim()==null?"0.00":parametros[53].trim(),2)).toString();
            String pComisionInter = (Utils.getValorFromAs400(parametros[54].trim()==null?"0.00":parametros[54].trim(),2)).toString();

            String pCostoExtra = (Utils.getValorFromAs400(parametros[55].trim()==null?"0.00":parametros[55].trim(),2)).toString();
            String pCostoPulsera = (Utils.getValorFromAs400(parametros[56].trim()==null?"0.00":parametros[56].trim(),2)).toString();
            String pCostoSticker = (Utils.getValorFromAs400(parametros[57].trim()==null?"0.00":parametros[57].trim(),2)).toString();

            solicitudTDD.put("numeroUnico",		numeroUnico);
            solicitudTDD.put("pNitApoderado",		parametros[43].trim());
            solicitudTDD.put("pDuiApoderado",		parametros[40].trim());
            solicitudTDD.put("pDomicilioCliente",    parametros[34].trim());
            solicitudTDD.put("pDuiCliente",			parametros[4].trim());
            solicitudTDD.put("pNumTar",				parametros[10].trim());
            solicitudTDD.put("pNumOtroDoc",		   	parametros[44].trim());
            solicitudTDD.put("pTipoOtroDoc",		   	"DOCUMENTO");
            solicitudTDD.put("pNitCliente",			parametros[45].trim());

            solicitudTDD.put("pMembresiaTD",			pMembresiaTD);
            solicitudTDD.put("pMembresiaTDC",		pMembresiaTDC);
            solicitudTDD.put("pMembresiaTDJ",		pMembresiaTDJ);
            solicitudTDD.put("pMembresiaTDO",		pMembresiaTDO);
            solicitudTDD.put("pMembresiaTDP", 		pMembresiaTDP);
            solicitudTDD.put("pMembresiaTDPF",		pMembresiaTDPF);

            solicitudTDD.put("pComisionLocal",		pComisionLocal);
            solicitudTDD.put("pComisionInter",		pComisionInter);

            solicitudTDD.put("pCostoExtra",  		pCostoExtra);
            solicitudTDD.put("pCostoPulsera",		pCostoPulsera);
            solicitudTDD.put("pCostoSticker",		pCostoSticker);

            solicitudTDD.put("pCiudadAgencia",		"SAN SALVADOR");
            solicitudTDD.put("pFechaFirma",			parametros[35].trim());
            solicitudTDD.put("pDireccionApoderado",	parametros[41].trim());
            solicitudTDD.put("pDomicilioFirma",		"SAN SALVADOR");
            solicitudTDD.put("pCodProductoCtaRelacionada", "");
            solicitudTDD.put("pIdDoc",idDoc);

            solicitudTDD.put("pDiaContrato", String.valueOf(calendario.get(Calendar.DAY_OF_MONTH)));
            solicitudTDD.put("pMesContrato", String.valueOf(MES[calendario.get(Calendar.MONTH)]));
            solicitudTDD.put("pAnioContrato",String.valueOf(calendario.get(Calendar.YEAR)));

            solicitudTDD.put("pTipoDoc",				parametros[3].trim());

        } catch (Exception e2) {
            log.info("........ ValidarContratosTDD.java Ocurrio un error al obtener datos de solicitudTDD, Error: {}", e2.getMessage());
            return false;
        }
        return true;
    }

    private ValidarContratosTDD() {
    }
}
