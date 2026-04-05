// file: src/main/java/fr/example/economy/resource/ResourceDefinitionsFile.java
package fr.example.economy.resource;

import java.util.List;

public class ResourceDefinitionsFile {

    private List<ResourceDefinition> resources;

    public ResourceDefinitionsFile() {}

    public List<ResourceDefinition> getResources() {
        return resources;
    }

    public void setResources(List<ResourceDefinition> resources) {
        this.resources = resources;
    }
}
