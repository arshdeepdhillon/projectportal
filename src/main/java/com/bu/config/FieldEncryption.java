/*
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored
 */
package com.bu.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class FieldEncryption {
    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public FieldEncryption( @Value("${FIELD_ENCRYPTION_KEY:}") String encodedKey ) {
        if ( encodedKey.isBlank() ) {
            throw new IllegalStateException( "FIELD_ENCRYPTION_KEY is required" );
        }
        byte[] raw = Base64.getDecoder().decode( encodedKey );
        if ( raw.length != 32 ) {
            throw new IllegalStateException( "FIELD_ENCRYPTION_KEY must decode to 32 bytes" );
        }
        this.key = new SecretKeySpec( raw, "AES" );
    }

    public byte[] encrypt( byte[] plaintext ) {
        try {
            byte[] nonce = new byte[12];
            random.nextBytes( nonce );
            Cipher cipher = Cipher.getInstance( "AES/GCM/NoPadding" );
            cipher.init( Cipher.ENCRYPT_MODE, key, new GCMParameterSpec( 128, nonce ) );
            byte[] ciphertext = cipher.doFinal( plaintext );
            ByteBuffer packet = ByteBuffer.allocate( 4 + nonce.length + ciphertext.length );
            packet.putInt( nonce.length ).put( nonce ).put( ciphertext );
            return packet.array();
        }
        catch ( Exception e ) {
            throw new IllegalStateException( "Encryption failed", e );
        }
    }

    public byte[] decrypt( byte[] packet ) {
        try {
            ByteBuffer buffer = ByteBuffer.wrap( packet );
            int nonceLength = buffer.getInt();
            if ( nonceLength != 12 || packet.length < 16 ) {
                throw new IllegalArgumentException( "Invalid encrypted payload" );
            }
            byte[] nonce = new byte[nonceLength];
            buffer.get( nonce );
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get( ciphertext );
            Cipher cipher = Cipher.getInstance( "AES/GCM/NoPadding" );
            cipher.init( Cipher.DECRYPT_MODE, key, new GCMParameterSpec( 128, nonce ) );
            return cipher.doFinal( ciphertext );
        }
        catch ( IllegalArgumentException e ) {
            throw e;
        }
        catch ( Exception e ) {
            throw new IllegalStateException( "Decryption failed", e );
        }
    }
}
