package designmultiverse;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 *
 * @author leningzi
 */

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "elementType"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = Artifact.class, name = "Artifact"),
    @JsonSubTypes.Type(value = InternalDependency.class, name = "InternalDependency")
})

public abstract class SliceElement {}