package cz.mendelu.cenagrivet.utils.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.function.Function;

@Getter
@AllArgsConstructor
public class ObjectResponse<T> {

    T content;

    // tovární metoda
    static public <I, T> ObjectResponse<T> of(I obj, Function<I, T> mapper) {
        int version = 1; // příklad metadat
        return new ObjectResponse<>(mapper.apply(obj), version);
    }

    // zde je místo pro metadata o obsahu:

    int version; // příklad metadat

}