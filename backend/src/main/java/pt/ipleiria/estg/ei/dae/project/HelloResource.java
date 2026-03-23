package pt.ipleiria.estg.ei.dae.project;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Path("/hello-world")
@Tag(name = "Health Check", description = "Health check and debug endpoints")
public class HelloResource {
    @GET
    @Produces("text/plain")
    @Operation(summary = "Health check")
    public String hello() {
        return "Hello, World!";
    }
}
