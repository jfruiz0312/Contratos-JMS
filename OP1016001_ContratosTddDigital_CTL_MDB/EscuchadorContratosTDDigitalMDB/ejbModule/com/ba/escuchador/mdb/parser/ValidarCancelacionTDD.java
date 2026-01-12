package com.ba.escuchador.mdb.parser;

import static com.ba.escuchador.mdb.util.Constantes.MES;
import static com.ba.escuchador.mdb.util.Constantes.MENSAJE1;
import static com.ba.escuchador.mdb.util.Constantes.TARJETITU;
import static com.ba.escuchador.mdb.util.Constantes.TARJEADI;
import static com.ba.escuchador.mdb.util.Constantes.COD0000000000000000;
import java.util.Calendar;
import java.util.Map;

import com.ba.escuchador.mdb.util.Utils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ValidarCancelacionTDD {
	private static Logger log = LogManager.getLogger(ValidarCancelacionTDD.class);

	public static boolean validarCartaCancelacionTDD(String mensaje, Map<String, Object> cancelacionTDD) {
		try {
			Calendar calendario = Calendar.getInstance();
			String[] parametros = Utils.obtenerParametros(mensaje);

			cancelacionTDD.put("pIndicador", parametros[0].trim());
			cancelacionTDD.put("pNombreCliente", parametros[1].trim());
			String doc = Utils.obtenerDocumentoUnico(parametros[2].trim());
			cancelacionTDD.put("pTipoDocumento", doc);
			cancelacionTDD.put("pNumeroDocumento", parametros[3].trim());
			cancelacionTDD.put("pNumeroTarjeta", parametros[4].trim());
			
			String tarjeta = "pNumTarjeta";
			String nombre = "pNombre";
			String tipoTDD = "pTipo";
			String descrip = "pDescripcion";
			int param = 4;

			for (int i = 1; i < 9; i++) {
				cancelacionTDD.put(tarjeta + i,
						!parametros[param].trim().equalsIgnoreCase(COD0000000000000000) ? parametros[param].trim()
								: "");
				param++;
				cancelacionTDD.put(nombre + i,
						!parametros[param].replace(" ", "").equalsIgnoreCase("") ? parametros[param].trim() : "");
				param++;
				String tipo = !parametros[param].replace(" ", "").equalsIgnoreCase("") ? parametros[param].trim() : "";
				if (tipo.equals("T")) {
					tipo = TARJETITU;
				} else if (tipo.equals("A")) {
					tipo = TARJEADI;
				}
				cancelacionTDD.put(tipoTDD + i, tipo);
				param++;
				cancelacionTDD.put(descrip + i,
						!parametros[param].replace(" ", "").equalsIgnoreCase("") ? parametros[param].trim() : "");
				param++;
			}
			cancelacionTDD.put("pFecha", parametros[36].trim());
			cancelacionTDD.put("pDireccionCliente", parametros[37].trim());
			cancelacionTDD.put("pCorreoCliente", parametros[38].trim());
			cancelacionTDD.put("pDia", String.valueOf(calendario.get(Calendar.DAY_OF_MONTH)));
			cancelacionTDD.put("pMes", String.valueOf(MES[calendario.get(Calendar.MONTH)]));
			cancelacionTDD.put("pAno", String.valueOf(calendario.get(Calendar.YEAR)));
			cancelacionTDD.put("pFirmado", "Y");
			cancelacionTDD.put("pCodprod", "0000");
			cancelacionTDD.put("pNumeroUnico", (Utils.removeChar(parametros[39], "0", true).trim()));
			cancelacionTDD.put("pTipoDoc", "CancelacionTDD");
			cancelacionTDD.put("pIdTransaccion", (Utils.removeChar(parametros[40], "0", true)));
			cancelacionTDD.put("pNumeroIntento", parametros[41].trim());
			cancelacionTDD.put("pFlagCancel", parametros[42].trim());
			cancelacionTDD.put("pFlagCancelCopia", parametros[43].trim());
			cancelacionTDD.put("pFlagLatinia", parametros[44].trim());
		} catch (Exception e2) {
			log.info("........ validarCartaCancelacionTDD.java Ocurrio un error al obtener datos de contratoTDD");
			log.info(MENSAJE1, e2.toString());
			return false;
		}
		return true;
	}

	private ValidarCancelacionTDD() {
	}
}
