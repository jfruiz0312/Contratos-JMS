package com.ba.escuchador.mdb.util;

import java.io.InputStream;
import java.util.Map;
import java.util.Properties;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


public class Configuracion {
	
	private static Logger log = LogManager.getLogger(Configuracion.class);
	private static Map<?, ?> parametros = new Properties();

	
	public static boolean inicializar(){
		InputStream file = null;
		try {
			file = Utils.class.getResourceAsStream("/tddDigital-config.properties");
				Properties prop = new Properties();
				prop.load(file);
				parametros = prop;
		} catch (Exception e) {
			log.info("Error al cargar properties");
			log.info(e);
			return false;
		}
		return true;
	}
	
	public static Map<?, ?> getParametros(){
		return parametros;
	}
	
	public static String getParametro(String key){
		return (String) parametros.get(key);
	}

	private Configuracion() {
	}
}
