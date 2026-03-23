package pt.ipleiria.estg.ei.dae.project.exceptions;

import java.util.logging.Logger;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import pt.ipleiria.estg.ei.dae.project.dtos.http.ErrorResponseDTO;

@Provider
public class EJBExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger logger = Logger.getLogger(EJBExceptionMapper.class.getName());


    @Override
    public Response toResponse(Throwable ex) {
        Throwable cause = unwrap(ex);

        logger.warning("[ExceptionMapper] Caught: " + ex.getClass().getName() +
                " → Root cause: " + cause.getClass().getName() +
                " | Message: " + cause.getMessage());

        if (cause instanceof IllegalArgumentException) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponseDTO(cause.getMessage()))
                    .build();
        }

        if (cause instanceof EntityNotFoundException) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponseDTO(cause.getMessage()))
                    .build();
        }

        if (cause instanceof IllegalStateException) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO(cause.getMessage()))
                    .build();
        }

        if (cause instanceof SecurityException) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity(new ErrorResponseDTO(cause.getMessage()))
                    .build();
        }

        if (cause instanceof OptimisticLockException) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponseDTO("The resource you are trying to update has been modified by another transaction. Please reload and try again."))
                    .build();
        }

        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(new ErrorResponseDTO("Unexpected server error"))
                .build();
    }

    private Throwable unwrap(Throwable ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) {
            Throwable next = cause.getCause();
            String pkg = next.getClass().getPackageName();
            if (pkg != null && (pkg.startsWith("pt.ipleiria") || pkg.startsWith("java.")))
                break;
            cause = next;
        }
        return cause;
    }
}
