package com.ba.escuchador.mdb.parser;

import static com.ba.escuchador.mdb.util.Constantes.MES;
import java.util.Calendar;
import java.util.Map;
import java.text.SimpleDateFormat;

import com.ba.escuchador.mdb.util.Utils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ValidarRenovacionTDD {
	private static Logger log = LogManager.getLogger(ValidarRenovacionTDD.class);

	public static boolean validarCartaRenovacionTDD(String mensaje, Map<String, Object> renovacionTDD) {

		try {
			String[] parametros = Utils.obtenerParametros(mensaje);
			Calendar calendario = Calendar.getInstance();

			renovacionTDD.put("pIndicador", parametros[0].trim());
			renovacionTDD.put("pNumeroTarjeta", parametros[1].trim());
			renovacionTDD.put("pNumeroTarjetaEntregar", parametros[2].trim());

			renovacionTDD.put("pNumeroDocumento", parametros[3].trim());
			renovacionTDD.put("pDescripcionTarjeta", parametros[4].trim());
			renovacionTDD.put("pNombreCliente", parametros[5].trim());
			renovacionTDD.put("pDireccionCliente", parametros[6].trim());
			renovacionTDD.put("pCorreoCliente", parametros[7].trim());
			renovacionTDD.put("pNumeroUnico", (Utils.removeChar(parametros[8], "0", true)).trim());
			renovacionTDD.put("pIdTransaccion", (Utils.removeChar(parametros[9], "0", true)));
			String doc = Utils.obtenerDocumentoUnico(parametros[10].trim());
			renovacionTDD.put("pTipoDocumento", doc);

			renovacionTDD.put("pDia", String.valueOf(calendario.get(Calendar.DAY_OF_MONTH)));
			renovacionTDD.put("pMes", String.valueOf(MES[calendario.get(Calendar.MONTH)]));
			renovacionTDD.put("pAno", String.valueOf(calendario.get(Calendar.YEAR)));
			String lugarFecha = renovacionTDD.get("pDia") + " de " + ((String) renovacionTDD.get("pMes")).toLowerCase()
					+ " de " + renovacionTDD.get("pAno");

			renovacionTDD.put("pLugarFecha", lugarFecha);
			String fechaHora = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(Calendar.getInstance().getTime());
			renovacionTDD.put("pFecha",  fechaHora);
			renovacionTDD.put("pFirmado", "Y");
			renovacionTDD.put("pCodprod", "0000");
			renovacionTDD.put("pTipoDoc", "RenovacionTDD");
			renovacionTDD.put("pNumeroIntento", "0");
			renovacionTDD.put("pFlagRenova", "0");
			renovacionTDD.put("pFlagRenovaCopi", "0");
			renovacionTDD.put("pFlagLatinia", "0");
		
		} catch (Exception e) {
			log.error("Error en validarCartaRenovacionTDD: {}", e.toString(), e);
			return false;
		}

		return true;
	}

	private ValidarRenovacionTDD() {
	}
}
