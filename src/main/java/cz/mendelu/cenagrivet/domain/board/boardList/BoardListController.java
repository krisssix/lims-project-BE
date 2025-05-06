package cz.mendelu.cenagrivet.domain.board.boardList;

import cz.mendelu.cenagrivet.domain.board.boardList.requests.BoardListRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.requests.ListsOrderRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.responses.BoardListResponse;
import cz.mendelu.cenagrivet.domain.board.boardList.responses.ListOrderResponse;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import jakarta.validation.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("boardList")
@Validated
public class BoardListController {
    private final BoardListService boardListService;
    private final ProjectService projectService;
    @Autowired
    public BoardListController(BoardListService boardListService, ProjectService projectService) {
        this.boardListService = boardListService;
        this.projectService = projectService;
    }

    @PostMapping(value = "/", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Valid
    public ObjectResponse<BoardListResponse> createBoardList(@Valid @RequestBody BoardListRequest boardListRequest) {
        BoardList boardList = new BoardList();
        boardListRequest.toBoardList(boardList, projectService);
        BoardList response = boardListService.createBoardList(boardList).orElseThrow(ValidationException::new);
        return ObjectResponse.of(response, BoardListResponse::new);
    }

    @GetMapping(value = "/allByProject/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<BoardListResponse> getAllListByProjectId(@PathVariable Long projectId) throws NotFoundException {
        List<BoardList> listsByProjectId = boardListService.getBoardsListsByProjectId(projectId);
        List<BoardListResponse> listsResponse = listsByProjectId.stream().map(BoardListResponse::new).toList();
        return new ArrayResponse<>(listsResponse, listsResponse.size());
    }

    @PatchMapping(value = "/listsOrder/", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<ListOrderResponse> listsOrderChanged(@Valid @RequestBody ListsOrderRequest listsOrderRequest) throws NotFoundException {
        List<BoardList> boardLists = boardListService.changeListsOrder(listsOrderRequest);
        List<ListOrderResponse> listsOrderResponse = boardLists.stream().map(ListOrderResponse::new).toList();
        return new ArrayResponse<>(listsOrderResponse, listsOrderResponse.size());
    }

}
