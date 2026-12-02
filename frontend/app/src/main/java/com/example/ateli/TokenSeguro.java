
package com.example.ateli;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.GeneralSecurityException;
import java.io.IOException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class TokenSeguro {

    private static final String KEYSTORE = "AndroidKeyStore";

    private static final String ALIAS = "atelie_jwt_key";

    private static final String ALGORITMO =
            "AES/GCM/NoPadding";

    private TokenSeguro() { }

    private static synchronized SecretKey obterChave()
            throws GeneralSecurityException, IOException {

        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);

        keyStore.load(null);

        if (keyStore.containsAlias(ALIAS)) {

            return (SecretKey) keyStore.getKey(ALIAS, null);
        }

        KeyGenerator gerador = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE
        );

        KeyGenParameterSpec configuracao =
                new KeyGenParameterSpec.Builder(
                        ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT
                                | KeyProperties.PURPOSE_DECRYPT
                )
                        .setBlockModes(
                                KeyProperties.BLOCK_MODE_GCM
                        )
                        .setEncryptionPaddings(
                                KeyProperties.ENCRYPTION_PADDING_NONE
                        )
                        .setKeySize(256)
                        .setRandomizedEncryptionRequired(true)
                        .build();

        gerador.init(configuracao);

        return gerador.generateKey();
    }

    public static String criptografar(String token)
            throws GeneralSecurityException, IOException {

        Cipher cipher = Cipher.getInstance(ALGORITMO);

        cipher.init(
                Cipher.ENCRYPT_MODE,
                obterChave()
        );

        byte[] iv = cipher.getIV();

        byte[] criptografado = cipher.doFinal(
                token.getBytes(StandardCharsets.UTF_8)
        );

        return Base64.encodeToString(iv, Base64.NO_WRAP)
                + ":"
                + Base64.encodeToString(
                criptografado,
                Base64.NO_WRAP
        );
    }

    public static String descriptografar(String valor)
            throws GeneralSecurityException, IOException {

        String[] partes = valor.split(":", -1);

        if (partes.length != 2) {
            throw new GeneralSecurityException(
                    "Formato de token inválido"
            );
        }

        byte[] iv = Base64.decode(
                partes[0],
                Base64.NO_WRAP
        );

        byte[] criptografado = Base64.decode(
                partes[1],
                Base64.NO_WRAP
        );

        Cipher cipher = Cipher.getInstance(ALGORITMO);

        GCMParameterSpec parametros =
                new GCMParameterSpec(128, iv);

        cipher.init(
                Cipher.DECRYPT_MODE,
                obterChave(),
                parametros
        );

        byte[] original = cipher.doFinal(criptografado);

        return new String(
                original,
                StandardCharsets.UTF_8
        );
    }
}
