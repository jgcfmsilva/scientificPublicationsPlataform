package pt.ipleiria.estg.ei.dae.project.helpers;

import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import org.jboss.resteasy.plugins.providers.multipart.InputPart;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

public class MultipartHelper {

    public static InputPart getPart(MultipartFormDataInput input, String fieldName) {
        Map<String, List<InputPart>> formDataMap = input.getFormDataMap();
        if (formDataMap == null) return null;
        List<InputPart> parts = formDataMap.get(fieldName);
        if (parts == null || parts.isEmpty()) return null;
        return parts.get(0);
    }

    public static String getTextField(MultipartFormDataInput input, String fieldName) throws Exception {
        InputPart part = getPart(input, fieldName);
        if (part == null) return null;
        part.setMediaType(MediaType.valueOf("text/plain; charset=UTF-8"));
        return part.getBody(String.class, null);
    }

    public static InputStream getFileStream(MultipartFormDataInput input, String fieldName) throws Exception {
        InputPart part = getPart(input, fieldName);
        if (part == null) return null;
        return part.getBody(InputStream.class, null);
    }

    public static String getFileName(InputPart filePart) {
        if (filePart == null) return null;
        MultivaluedMap<String, String> headers = filePart.getHeaders();
        if (headers == null) return null;

        String contentDisp = headers.getFirst("Content-Disposition");
        if (contentDisp == null) return null;

        for (String segment : contentDisp.split(";")) {
            segment = segment.trim();
            if (segment.startsWith("filename")) {
                String filename = segment.substring(segment.indexOf('=') + 1).trim().replace("\"", "");
                return filename.isEmpty() ? null : filename;
            }
        }
        return null;
    }
}