package com.inventario.gestion.service;

import com.inventario.gestion.dto.CodigoRecuperarResponseDto;
import com.inventario.gestion.dto.RecuperarPasswordRequestDto;
import com.inventario.gestion.dto.RestablecerPasswordRequestDto;

public interface AuthService {

    CodigoRecuperarResponseDto recuperarPassword(RecuperarPasswordRequestDto request);

    void restablecerPassword(RestablecerPasswordRequestDto request);
    
}
