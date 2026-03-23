package pt.ipleiria.estg.ei.dae.project.exceptions;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;

@Provider
public class JsonExceptionMapper implements ExceptionMapper<Exception> {
    @Override
    public Response toResponse(Exception ex) {
        Throwable root = rootCause(ex);

        if (root instanceof UnrecognizedPropertyException ure) {
            return badRequest("Campo inesperado no payload: '" + ure.getPropertyName() + "'");
        }

        if (root instanceof InvalidFormatException ife) {
            String fieldPath = ife.getPath() != null && !ife.getPath().isEmpty()
                    ? ife.getPath().get(ife.getPath().size() - 1).getFieldName()
                    : ife.getPathReference();

            String message = "Valor inválido para o campo '" + fieldPath + "'";
            if (ife.getTargetType() != null && "RoleEnum".equals(ife.getTargetType().getSimpleName())) {
                message = "Valor inválido para o campo 'role'. Valores aceites: admin, colaborador, responsavel.";
            }
            return badRequest(message);
        }

        if (root instanceof MismatchedInputException mie) {
            String fieldPath = mie.getPath() != null && !mie.getPath().isEmpty()
                    ? mie.getPath().get(mie.getPath().size() - 1).getFieldName()
                    : mie.getPathReference();
            return badRequest("Formato inválido no campo '" + fieldPath + "'");
        }

        if (root instanceof JsonParseException) {
            return badRequest("JSON malformado.");
        }

        throw new RuntimeException(ex);
    }

    private static Throwable rootCause(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null && cur.getCause() != cur) cur = cur.getCause();
        return cur;
    }

    private static Response badRequest(String message) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponseDTO(message))
                .build();
    }
}
