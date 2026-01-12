package com.ba.escuchador.mdb.connection;

import java.net.URL;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.ba.escuchador.mdb.util.Configuracion;
import com.ba.escuchador.mdb.util.Constantes;
import com.latinia.limsp.j2ee.adaptors.ws.Ws_adaptor;
import com.latinia.limsp.j2ee.adaptors.ws.Ws_adaptorLocator;
import com.latinia.limsp.j2ee.adaptors.ws.Ws_adaptorPortStub;
import com.latinia.limsp.ldata.mbinarystorefacade.ws.Ws_ld_mbinarystore;
import com.latinia.limsp.ldata.mbinarystorefacade.ws.Ws_ld_mbinarystoreLocator;
import com.latinia.limsp.ldata.mbinarystorefacade.ws.Ws_ld_mbinarystorePortStub;

/**
 * Singleton para gestionar las conexiones a los servicios de Latinia.
 *
 * Esta clase resuelve el problema de crear nuevas conexiones en cada llamada,
 * reutilizando las instancias de los stubs de Latinia de forma thread-safe.
 *
 * Beneficios:
 * - Reduce el overhead de crear conexiones repetidamente
 * - Manejo centralizado de credenciales
 * - Reconexion automatica en caso de error
 */
public class LatiniaConnectionManager {

    private static final Logger LOG = LogManager.getLogger(LatiniaConnectionManager.class);

    private static volatile LatiniaConnectionManager instance;
    private static final Object LOCK = new Object();

    // Configuracion
    private final String urlAdaptorWs;
    private final String urlBinaryStorage;
    private final String refProduct;
    private final String pswProduct;
    private final String refCompany;

    // Stubs de conexion (volatile para visibilidad entre threads)
    private volatile Ws_adaptorPortStub adaptorStub;
    private volatile Ws_ld_mbinarystorePortStub binaryStoreStub;

    // Timestamp de ultima inicializacion (para posible reconexion)
    private volatile long lastInitTime = 0;
    private static final long RECONNECT_INTERVAL_MS = 300000; // 5 minutos

    private LatiniaConnectionManager() {
        this.urlAdaptorWs = Configuracion.getParametro(Constantes.LATINIA_URL_ADAPTOR);
        this.urlBinaryStorage = Configuracion.getParametro(Constantes.LATINIA_URL_BINARY);
        this.refProduct = Configuracion.getParametro(Constantes.LATINIA_REF_PRODUCT);
        this.pswProduct = Configuracion.getParametro(Constantes.LATINIA_PSW_PRODUCT);
        this.refCompany = Configuracion.getParametro(Constantes.LATINIA_COMPANY);

        LOG.info("LatiniaConnectionManager inicializado con URL Adaptor: {}, URL Binary: {}",
                urlAdaptorWs, urlBinaryStorage);
    }

    /**
     * Obtiene la instancia unica del manager (Double-Checked Locking)
     */
    public static LatiniaConnectionManager getInstance() {
        if (instance == null) {
            synchronized (LOCK) {
                if (instance == null) {
                    instance = new LatiniaConnectionManager();
                }
            }
        }
        return instance;
    }

    /**
     * Obtiene el stub del Adaptor de Latinia.
     * Crea la conexion si no existe o si ha pasado el intervalo de reconexion.
     */
    public Ws_adaptorPortStub getAdaptorStub() throws Exception {
        if (adaptorStub == null || shouldReconnect()) {
            synchronized (LOCK) {
                if (adaptorStub == null || shouldReconnect()) {
                    initializeAdaptorStub();
                }
            }
        }
        return adaptorStub;
    }

    /**
     * Obtiene el stub del BinaryStore de Latinia.
     * Crea la conexion si no existe o si ha pasado el intervalo de reconexion.
     */
    public Ws_ld_mbinarystorePortStub getBinaryStoreStub() throws Exception {
        if (binaryStoreStub == null || shouldReconnect()) {
            synchronized (LOCK) {
                if (binaryStoreStub == null || shouldReconnect()) {
                    initializeBinaryStoreStub();
                }
            }
        }
        return binaryStoreStub;
    }

    /**
     * Obtiene la compania configurada para Latinia
     */
    public String getRefCompany() {
        return refCompany;
    }

    /**
     * Fuerza la reconexion de todos los stubs.
     * Util cuando se detecta un error de conexion.
     */
    public void forceReconnect() {
        synchronized (LOCK) {
            LOG.info("Forzando reconexion a servicios de Latinia");
            adaptorStub = null;
            binaryStoreStub = null;
            lastInitTime = 0;
        }
    }

    private void initializeAdaptorStub() throws Exception {
        try {
            LOG.info("Inicializando conexion al WS Adaptor de Latinia: {}", urlAdaptorWs);
            Ws_adaptor adaptor = new Ws_adaptorLocator();
            adaptorStub = (Ws_adaptorPortStub) adaptor.getws_adaptorPort(new URL(urlAdaptorWs));
            adaptorStub.setUsername(refProduct);
            adaptorStub.setPassword(pswProduct);
            lastInitTime = System.currentTimeMillis();
            LOG.info("Conexion al WS Adaptor establecida correctamente");
        } catch (Exception e) {
            LOG.error("Error al inicializar conexion al WS Adaptor: {}", e.getMessage());
            adaptorStub = null;
            throw e;
        }
    }

    private void initializeBinaryStoreStub() throws Exception {
        try {
            LOG.info("Inicializando conexion al WS BinaryStore de Latinia: {}", urlBinaryStorage);
            Ws_ld_mbinarystore serviceLDBinaryStore = new Ws_ld_mbinarystoreLocator();
            binaryStoreStub = (Ws_ld_mbinarystorePortStub) serviceLDBinaryStore
                    .getws_ld_mbinarystorePort(new URL(urlBinaryStorage));
            binaryStoreStub.setUsername(refProduct);
            binaryStoreStub.setPassword(pswProduct);
            lastInitTime = System.currentTimeMillis();
            LOG.info("Conexion al WS BinaryStore establecida correctamente");
        } catch (Exception e) {
            LOG.error("Error al inicializar conexion al WS BinaryStore: {}", e.getMessage());
            binaryStoreStub = null;
            throw e;
        }
    }

    private boolean shouldReconnect() {
        return (System.currentTimeMillis() - lastInitTime) > RECONNECT_INTERVAL_MS;
    }

    /**
     * Sube un archivo PDF al BinaryStore de Latinia.
     *
     * @param pdfBytes bytes del PDF a subir
     * @param codigo codigo del tipo de documento (ej: "522")
     * @return nombre del archivo generado en Latinia
     */
    public String uploadPdfToBinaryStore(byte[] pdfBytes, String codigo) throws Exception {
        if (pdfBytes == null || pdfBytes.length == 0) {
            LOG.warn("Se intento subir un PDF vacio al BinaryStore");
            return "";
        }

        try {
            Ws_ld_mbinarystorePortStub stub = getBinaryStoreStub();
            String pdfName = stub.writeBinaryData(refCompany, codigo, pdfBytes);
            LOG.info("PDF subido exitosamente al BinaryStore: {}", pdfName);
            return pdfName;
        } catch (Exception e) {
            LOG.error("Error al subir PDF al BinaryStore, intentando reconexion: {}", e.getMessage());
            forceReconnect();
            // Reintento unico despues de reconexion
            Ws_ld_mbinarystorePortStub stub = getBinaryStoreStub();
            return stub.writeBinaryData(refCompany, codigo, pdfBytes);
        }
    }

    /**
     * Envia un mensaje a traves del Adaptor de Latinia.
     *
     * @param message mensaje XML a enviar
     */
    public void sendMessage(String message) throws Exception {
        try {
            Ws_adaptorPortStub stub = getAdaptorStub();
            stub.putMessage(message);
            LOG.info("Mensaje enviado exitosamente a Latinia");
        } catch (Exception e) {
            LOG.error("Error al enviar mensaje a Latinia, intentando reconexion: {}", e.getMessage());
            forceReconnect();
            // Reintento unico despues de reconexion
            Ws_adaptorPortStub stub = getAdaptorStub();
            stub.putMessage(message);
        }
    }
}
