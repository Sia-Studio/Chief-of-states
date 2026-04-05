package fr.example.map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.nio.file.Path;

public class StateWriter {

    private static final String STATE_FOLDER = "resources_ldn/map/states";

    private static final ObjectMapper mapper = new ObjectMapper();

    public static void saveState(State st) throws Exception {

        ObjectNode obj = mapper.createObjectNode();
        obj.put("id", st.getId());
        obj.put("owner", st.getOwner());
        obj.put("type", st.getType());

        ArrayNode arr = mapper.createArrayNode();
        for (int c : st.getCantons()) {
            arr.add(c);
        }
        obj.set("cantons", arr);

        Path path = Path.of(STATE_FOLDER, st.getId() + ".json");

        mapper.writerWithDefaultPrettyPrinter()
                .writeValue(new File(path.toFile().getPath()), obj);
    }
}
