package com.ba.escuchador.mdb.util;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Security;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfSignatureAppearance;
import com.itextpdf.text.pdf.PdfStamper;
import com.itextpdf.text.pdf.security.BouncyCastleDigest;
import com.itextpdf.text.pdf.security.MakeSignature;
import com.itextpdf.text.pdf.security.PrivateKeySignature;

public class FirmaDigital {

	public static final Logger LOG = LogManager.getLogger(FirmaDigital.class);

	public static void firmarPDF(String pdfOriginal, String pdfFirmado, String certificado, String password) {
		// ........ firma digital
		LOG.info("INICIANDO GENERACION DE FIRMA ELECTRONICA");
		Security.addProvider(new org.bouncycastle.jce.provider.BouncyCastleProvider());
		try {
			KeyStore ks = KeyStore.getInstance("pkcs12", "BC");
			ks.load(new FileInputStream(certificado), password.toCharArray());
			String alias = (String) ks.aliases().nextElement();
			PrivateKey key = (PrivateKey) ks.getKey(alias, "123".toCharArray());
			java.security.cert.Certificate[] chain = ks.getCertificateChain(alias);
			PdfReader reader = new PdfReader(pdfOriginal);
			FileOutputStream fout = new FileOutputStream(pdfFirmado);
			PdfStamper stp = PdfStamper.createSignature(reader, fout, '\0');
			PdfSignatureAppearance sap = stp.getSignatureAppearance();
			sap.setReason("Banco Agricola Approve");
			sap.setLocation("El_Salvador");
			sap.setVisibleSignature(new Rectangle(36, 748, 144, 780), 1, null);
			PrivateKeySignature pks = new PrivateKeySignature(key, "SHA-256", ks.getProvider().getName());
			BouncyCastleDigest digestBC = new BouncyCastleDigest();
			MakeSignature.signDetached(sap, digestBC, pks, chain, null, null, null,
					0, MakeSignature.CryptoStandard.CMS);
			stp.close();
			LOG.info("GENERACION DE LA FIRMA ELECTRONICA: LA FIRMA SE GENERO EXITOSAMENTE");

		} catch (Exception e) {
			LOG.info("GENERACION DE LA FIRMA ELECTRONICA: ERROR EN GENERACION DE LA FIRMA {}", e.toString());
			LOG.info("{} -- {}", e.getMessage(), e.getCause());
			LOG.error(e);
		}
	}
	private FirmaDigital() {	
	}
}
