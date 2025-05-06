package cz.mendelu.cenagrivet.domain.board.boardList.requests;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ListsOrderRequest {

    @NotNull
    List<ListOrderRequest> listOrderRequests;
}
