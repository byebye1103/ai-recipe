package com.byebye0316.common.utils;

import com.byebye0316.common.props.JwtProp;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    public static final String CLAIM_USER_NAME = "userName";

    private final JwtProp jwtProp;
    private final SecretKey signingKey;

    public JwtUtil(JwtProp jwtProp) {
        this.jwtProp = jwtProp;
        this.signingKey = Keys.hmacShaKeyFor(jwtProp.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String userId, String userName) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + jwtProp.getExpireMinutes() * 60 * 1000);
        return Jwts.builder()
                   .subject(userId)
                   .claim(CLAIM_USER_NAME, userName)
                   .issuedAt(now)
                   .expiration(expiration)
                   .signWith(signingKey)
                   .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                   .verifyWith(signingKey)
                   .build()
                   .parseSignedClaims(token)
                   .getPayload();
    }

    public String getUserIdFromToken(String token) {
        return parseToken(token).getSubject();
    }

    public String getUserNameFromToken(String token) {
        return parseToken(token).get(CLAIM_USER_NAME, String.class);
    }
}
