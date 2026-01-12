package com.ba.escuchador.mdb.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Base64;
import java.util.StringTokenizer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Utils {

	private static final String[] mLetrasValorNegativoAs400 = new String[] { "}", "J", "K", "L", "M", "N", "O", "P",
			"Q", "R" };

	private static final String[] mNumerosValorNegativoAs400 = new String[] { "0", "1", "2", "3", "4", "5", "6", "7",
			"8", "9" };

	public static final String ADD_HOURS = "ADD_HOURS";
	public static final Logger log = LogManager.getLogger(Utils.class);

	public static byte[] hexStringToByteArray(String s) {
		int len = s.length();
		byte[] data = new byte[len / 2];
		for (int i = 0; i < len; i += 2) {
			data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4) + Character.digit(s.charAt(i + 1), 16));
		}
		return data;
	}

	public static String[] parametros(String mensaje, String separador) {
		String[] ret = null;
		String charact = "";
		if (separador.length() > 0) {
			charact = separador;
		} else {
			charact = mensaje.substring(2, 3);
		}
		log.info("MDB separador : {}", charact);
		ret = mensaje.split(charact);

		return ret;
	}

	public static String[] obtenerParametros(String contenidoTrama) {
		String[] propiedades = null;

		try {
			StringTokenizer tokens = new StringTokenizer(contenidoTrama, "!");
            log.info("obtenerParametros, numero de tokens: {}", tokens.countTokens());
			int i = 0;

			for (propiedades = new String[tokens.countTokens()]; tokens.hasMoreTokens(); ++i) {
				String token = tokens.nextToken();
				propiedades[i] = token;
			}


            log.info("obtenerParametros, propiedades obtenidas: {}", (Object) propiedades);
        } catch (Exception e) {
			e.printStackTrace();
			log.info("Sucedio un error al obtener los datos de la trama request: {}", e.toString());
			throw e;
		}

		return propiedades;
	}
	
	public static String obtenerDocumentoUnico(String doc) {
		try {
			if (doc.equals("DUI")) {
				doc = "DUI";
			} else if (doc.equals("RES")) {
				doc = "Carnet de residente";
			} else if (doc.equals("PAS")) {
				doc = "Pasaporte";
			} else {
				String alterdoc = "Otro documento (<NAME>)";
				alterdoc = alterdoc.replace("<NAME>", doc);
				doc = alterdoc;
			}
		} catch (Exception e) {
			log.info("Sucedio un error al obtener el documento: {}", e.toString());
		}
		return doc;
	}

//		generar espacios para armar tramas a IBS
	public static String pad(String str, int len, boolean fillRight) {
		if (str.length() < len) {
			StringBuilder sb = new StringBuilder();
			while (sb.length() < len - str.length()) {
				sb.append("         ");
			}
			sb.setLength(len - str.length());
			str = (fillRight) ? (str + sb) : (sb + str);
		}

		return str.substring(0, len);
	}

	public static String pad(String str, int len) {
		return pad(str, len, true);
	}

	public static String generarIdSolicitud(){
		String resultado = null;

		try {
			// IR20090730 Genera un hash usando como semilla "dato" mas el
			// System.currentTimeMillis()
			// de nuevo utiliza System.currentTimeMillis() para leer los 8 caracteres del
			// hash anterior
			// comenzando en una pocision aleatoria basada en el tiempo.
			resultado = "123456789";
		} catch (Exception e) {
			log.info("Error generando id de Solicitud [{}]", e.getMessage());
		}

		return resultado;
	}

	public static String encodeFileToBase64(String sourceFile) throws IOException {
		File file = new File(sourceFile);
		byte[] bytes = loadFile(file);
		return Base64.getEncoder().encodeToString(bytes);
	}

	public static byte[] loadFile(File file) throws IOException {
		InputStream is = new FileInputStream(file);
		long length = file.length();
		byte[] bytes = new byte[(int) length];
		try {
			int offset = 0;
			int numRead = 0;
			while (offset < bytes.length && (numRead = is.read(bytes, offset, bytes.length - offset)) >= 0) {
				offset += numRead;
			}

			if (offset < bytes.length) {
				throw new IOException("No se pudo leer el archivo por completo: " + file.getName());
			}
		} finally {
		    is.close();
		  }
		return bytes;
	}

	public static String completeLeftWith(String data, char character, int length) {
		return complete(data, character, length, true);
	}

	public static String completeRightWith(String data, char character, int length) {
		return complete(data, character, length, false);
	}

	private static String complete(String data, char character, int length, boolean left) {
		String ret = null;
		if (data == null)
			data = "";
		if (data.length() > length) {
			ret = data.substring(0, length);
		} else {
			StringBuilder f = new StringBuilder();
			for (int i = 0; i < length - data.length(); i++)
				f.append(character);
			if (left) {
				ret = String.valueOf(f.toString()) + data;
			} else {
				ret = String.valueOf(data) + f.toString();
			}
		}
		return ret;
	}

	public static String removeChar(String argValue, String character, boolean isLeft) {
		if (isLeft) {
			while (argValue != null && argValue.startsWith(character)) {
				if (argValue.length() > 1) {
					argValue = argValue.substring(1);
					continue;
				}
				argValue = "";
			}
		} else {
			while (argValue != null && argValue.endsWith(character)) {
				if (argValue.length() > 1) {
					argValue = argValue.substring(0, argValue.length() - 1);
					continue;
				}
				argValue = "";
			}
		}
		return argValue;
	}

	public static BigDecimal getValorFromAs400(String valor, int scale) {
		BigDecimal valorRetorno = null;
		String last = valor.substring(valor.length() - 1);
		log.info("El valor de la ultima posicion es {}", last);
		int indice = getIndiceLetraValorNegativoAs400(last);
		if (indice >= 0) {
			String numero = mNumerosValorNegativoAs400[indice];
			try {
				valorRetorno = new BigDecimal(String.valueOf(valor.substring(0, valor.length() - 1)) + numero);
				valorRetorno = BigDecimal.valueOf(valorRetorno.doubleValue() * -1.0D);
			} catch (Exception e) {
				log.info("ERROR EN Helper.getValorFromAs400() al intentar parsear un valor negativo: {}",
						e.getMessage());
				valorRetorno = BigDecimal.ZERO;
			}
		} else {
			try {
				valorRetorno = new BigDecimal(valor);
			} catch (Exception e) {
				log.info("ERROR EN Helper.getValorFromAs400() al intentar parsear un valor positivo: {}",
						e.getMessage());
				valorRetorno = BigDecimal.ZERO;
			}
		}
		valorRetorno = valorRetorno.movePointLeft(scale);
		return valorRetorno;
	}

	public static int getIndiceLetraValorNegativoAs400(String letra) {
		int indice = -1;
		for (int i = 0; i < mLetrasValorNegativoAs400.length; i++) {
			String aLetra = mLetrasValorNegativoAs400[i];
			if (aLetra.equalsIgnoreCase(letra)) {
				indice = i;
				break;
			}
		}
		return indice;
	}
	
	private Utils() {
	}
}
