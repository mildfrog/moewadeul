package com.moewadeul.trust.identity.application;

import com.moewadeul.trust.identity.domain.CiHash;
import com.moewadeul.trust.identity.domain.CiHasher;
import com.moewadeul.trust.identity.domain.IdentityProperties;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** {@link Mac}은 스레드에 안전하지 않다. 그래서 호출할 때마다 새로 만든다. */
@Component
class HmacCiHasher implements CiHasher {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    HmacCiHasher(IdentityProperties properties) {
        this.key = new SecretKeySpec(properties.ciHmacKey().getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    @Override
    public CiHash hash(String ci) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return new CiHash(HexFormat.of().formatHex(mac.doFinal(ci.getBytes(StandardCharsets.UTF_8))));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("CI 해시를 만들 수 없습니다.", e);
        }
    }
}
