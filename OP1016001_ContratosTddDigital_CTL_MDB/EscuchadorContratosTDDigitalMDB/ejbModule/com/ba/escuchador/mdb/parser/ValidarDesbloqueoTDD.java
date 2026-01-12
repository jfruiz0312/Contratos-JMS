package com.ba.escuchador.mdb.parser;

import static com.ba.escuchador.mdb.util.Constantes.MES;
import static com.ba.escuchador.mdb.util.Constantes.MENSAJE1;
import java.util.Calendar;
import java.util.Map;
import com.ba.escuchador.mdb.util.Utils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ValidarDesbloqueoTDD {
	
	private static Logger log = LogManager.getLogger(ValidarDesbloqueoTDD.class);

	public static boolean validarCartaDesbloqueoTDD(String mensaje, Map<String, Object> desbloqueoTDD) {
		try {
			Calendar calendario = Calendar.getInstance();
			String[] parametros = Utils.obtenerParametros(mensaje);

			desbloqueoTDD.put("pIndicador", parametros[0].trim());
			desbloqueoTDD.put("pNombreCliente", parametros[1].trim());
			String doc = Utils.obtenerDocumentoUnico(parametros[2].trim());
			desbloqueoTDD.put("pTipoDocumento", doc);
			desbloqueoTDD.put("pNumeroDocumento", parametros[3].trim());
			desbloqueoTDD.put("pNumTarjeta1",
					!parametros[4].trim().equalsIgnoreCase("0000000000000000") ? parametros[4].trim() : "");
			desbloqueoTDD.put("pNumeroTarjeta", parametros[4].trim());
			desbloqueoTDD.put("pTipo1",
					!parametros[5].replace(" ", "").equalsIgnoreCase("") ? parametros[5].trim() : "");
			desbloqueoTDD.put("pFecha", parametros[6].trim());
			desbloqueoTDD.put("pDireccionCliente", parametros[7].trim());
			desbloqueoTDD.put("pCorreoCliente", parametros[8].trim());
			desbloqueoTDD.put("pDia", String.valueOf(calendario.get(Calendar.DAY_OF_MONTH)));
			desbloqueoTDD.put("pMes", String.valueOf(MES[calendario.get(Calendar.MONTH)]));
			desbloqueoTDD.put("pAno", String.valueOf(calendario.get(Calendar.YEAR)));
			desbloqueoTDD.put("pFirmado", "Y");
			desbloqueoTDD.put("pCodprod", "0000");
			desbloqueoTDD.put("pTelefono", parametros[9].trim());
			desbloqueoTDD.put("pNumeroUnico", (Utils.removeChar(parametros[10], "0", true)).trim());
			desbloqueoTDD.put("pIdTransaccion", (Utils.removeChar(parametros[11], "0", true)));
			desbloqueoTDD.put("pNumeroIntento", parametros[12].trim());
			desbloqueoTDD.put("pFlagDesblo", parametros[13].trim());
			desbloqueoTDD.put("pFlagDesbloCopia", parametros[14].trim());
			desbloqueoTDD.put("pFlagLatinia", parametros[15].trim());
		} catch (Exception e2) {
			log.info("........ validarCartadesbloqueoTDD.java Ocurrio un error al obtener datos de contratoTDD");
			log.info(MENSAJE1, e2.toString());
			return false;
		}
		return true;
	}

	private ValidarDesbloqueoTDD() {
	}
}