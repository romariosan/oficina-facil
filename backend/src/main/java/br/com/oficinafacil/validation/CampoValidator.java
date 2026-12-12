package br.com.oficinafacil.validation;

import br.com.oficinafacil.common.PlacaUtil;
import br.com.oficinafacil.common.Validacoes;
import br.com.oficinafacil.common.WhatsAppUtil;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.function.Predicate;

public final class CampoValidator {

    private CampoValidator() {}

    abstract static class Base {
        private boolean opcional;
        private Predicate<String> regra;

        protected void iniciar(boolean opcional, Predicate<String> regra) {
            this.opcional = opcional;
            this.regra = regra;
        }

        public boolean isValid(String valor, ConstraintValidatorContext context) {
            if (valor == null || valor.isBlank()) {
                return opcional;
            }
            return regra.test(valor);
        }
    }

    public static final class Nome extends Base implements ConstraintValidator<Campos.Nome, String> {
        @Override
        public void initialize(Campos.Nome annotation) {
            iniciar(false, Validacoes::nome);
        }
    }

    public static final class Cidade extends Base implements ConstraintValidator<Campos.Cidade, String> {
        @Override
        public void initialize(Campos.Cidade annotation) {
            iniciar(true, Validacoes::cidade);
        }
    }

    public static final class Celular extends Base implements ConstraintValidator<Campos.Celular, String> {
        @Override
        public void initialize(Campos.Celular annotation) {
            iniciar(annotation.opcional(), WhatsAppUtil::celularBrasileiro);
        }
    }

    public static final class Placa extends Base implements ConstraintValidator<Campos.Placa, String> {
        @Override
        public void initialize(Campos.Placa annotation) {
            iniciar(false, PlacaUtil::valida);
        }
    }

    public static final class Otp extends Base implements ConstraintValidator<Campos.Codigo, String> {
        @Override
        public void initialize(Campos.Codigo annotation) {
            iniciar(false, Validacoes::codigoOtp);
        }
    }

    public static final class Pix extends Base implements ConstraintValidator<Campos.Pix, String> {
        @Override
        public void initialize(Campos.Pix annotation) {
            iniciar(true, Validacoes::chavePix);
        }
    }

    public static final class EmailCampo extends Base implements ConstraintValidator<Campos.Email, String> {
        @Override
        public void initialize(Campos.Email annotation) {
            iniciar(false, Validacoes::email);
        }
    }

    public static final class ModeloCampo extends Base implements ConstraintValidator<Campos.Modelo, String> {
        @Override
        public void initialize(Campos.Modelo annotation) {
            iniciar(true, Validacoes::modelo);
        }
    }
}
