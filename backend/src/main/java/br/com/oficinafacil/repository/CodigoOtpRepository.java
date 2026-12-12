package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.CodigoOtp;
import br.com.oficinafacil.domain.FinalidadeOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface CodigoOtpRepository extends JpaRepository<CodigoOtp, UUID> {

    Optional<CodigoOtp> findFirstByWhatsappAndFinalidadeAndUtilizadoFalseOrderByCriadoEmDesc(
            String whatsapp, FinalidadeOtp finalidade);

    Optional<CodigoOtp> findFirstByWhatsappAndFinalidadeOrderByCriadoEmDesc(
            String whatsapp, FinalidadeOtp finalidade);

    long countByWhatsappAndFinalidadeAndCriadoEmAfter(String whatsapp, FinalidadeOtp finalidade, Instant depois);
}
