package com.inventario.gestion.service;

import static com.inventario.gestion.config.ConstantesErrorResponse.CODIGO_EXPIRADO;
import static com.inventario.gestion.config.ConstantesErrorResponse.CODIGO_INCORRECTO;
import static com.inventario.gestion.config.ConstantesErrorResponse.USUARIO_NO_ENCONTRADO;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.inventario.gestion.dto.CodigoRecuperarResponseDto;
import com.inventario.gestion.dto.RecuperarPasswordRequestDto;
import com.inventario.gestion.dto.RestablecerPasswordRequestDto;
import com.inventario.gestion.exception.CodigoExpiradoException;
import com.inventario.gestion.exception.CodigoInvalidoException;
import com.inventario.gestion.exception.UsuarioNoEncontradoException;
import com.inventario.gestion.model.PasswordResetToken;
import com.inventario.gestion.model.Usuario;
import com.inventario.gestion.repository.PasswordResetTokenRepository;
import com.inventario.gestion.repository.UsuarioRepository;
import com.inventario.gestion.security.PasswordConfig;

@Service 
public class AuthServiceImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordConfig passwordConfig;

    private final SecureRandom secureRandom = new SecureRandom();

    public AuthServiceImpl(
        UsuarioRepository usuarioRepository, PasswordResetTokenRepository passwordResetTokenRepository,
        PasswordConfig passwordConfig
    ){
        this.usuarioRepository = usuarioRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordConfig = passwordConfig;
    }

    @Transactional 
    @Override
    public CodigoRecuperarResponseDto recuperarPassword(RecuperarPasswordRequestDto request) {

        Usuario usuario = usuarioRepository.findByEmail(request.email())
            .orElseThrow(() -> new UsuarioNoEncontradoException(USUARIO_NO_ENCONTRADO));

        PasswordResetToken passwordResetToken = passwordResetTokenRepository.encontrarCodigoPorIdUsuario(usuario.getId())
            .orElse(null);

        String codigo = String.valueOf(secureRandom.nextInt(100_000, 1_000_000));

        if (passwordResetToken != null) {

            passwordResetToken.setToken(codigo);
            passwordResetToken.setExpiracion(LocalDateTime.now().plusMinutes(10));

            PasswordResetToken tokenGuardado = passwordResetTokenRepository.save(passwordResetToken);

            return CodigoRecuperarResponseDto
                .builder()
                    .codigoString(tokenGuardado.getToken())
                .build();
        } 

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(codigo)
                .expiracion(LocalDateTime.now().plusMinutes(10))
                .usuario(usuario)
                .build();

        PasswordResetToken tokenGuardado = passwordResetTokenRepository.save(resetToken);

        return CodigoRecuperarResponseDto
            .builder()
                .codigoString(tokenGuardado.getToken())
            .build();
    }

    @Transactional
    @Override
    public void restablecerPassword(RestablecerPasswordRequestDto request) {

        PasswordResetToken resetToken = passwordResetTokenRepository.encontrarPorToken(request.codigo())
            .orElseThrow(() -> new CodigoInvalidoException(CODIGO_INCORRECTO));

        if (resetToken.getExpiracion().isBefore(LocalDateTime.now())) {
            throw new CodigoExpiradoException(CODIGO_EXPIRADO);
        }

        Usuario usuario = resetToken.getUsuario();

        if (!usuario.getEmail().equals(request.email())) {
            throw new CodigoInvalidoException(CODIGO_INCORRECTO);
        }

        usuario.setPassword(passwordConfig.passwordEncoder().encode(request.nuevaPassword()));

        usuarioRepository.save(usuario);

        passwordResetTokenRepository.delete(resetToken);
    }

}

