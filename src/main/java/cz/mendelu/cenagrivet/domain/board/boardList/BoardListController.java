package cz.mendelu.cenagrivet.domain.board.boardList;

import cz.mendelu.cenagrivet.domain.board.boardCardTimer.CardTimerService;
import cz.mendelu.cenagrivet.domain.board.boardList.requests.BoardListRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.requests.ListNameRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.requests.ListsOrderRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.responses.BoardListResponse;
import cz.mendelu.cenagrivet.domain.board.boardList.responses.ListNameResponse;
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
    private final CardTimerService cardTimerService;

    @Autowired
    public BoardListController(BoardListService boardListService, ProjectService projectService, CardTimerService cardTimerService) {
        this.boardListService = boardListService;
        this.projectService = projectService;
        this.cardTimerService = cardTimerService;
    }

    @PostMapping(value = "/", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Valid
    public ObjectResponse<BoardListResponse> createBoardList(@Valid @RequestBody BoardListRequest boardListRequest) {
        BoardList boardList = new BoardList();
        boardListRequest.toBoardList(boardList, projectService);
        BoardList response = boardListService.createBoardList(boardList).orElseThrow(ValidationException::new);
        return new ObjectResponse<>(new BoardListResponse(response, cardTimerService),1);
    }

    @GetMapping(value = "/allByProject/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<BoardListResponse> getAllListByProjectId(@PathVariable Long projectId) throws NotFoundException {
        List<BoardList> listsByProjectId = boardListService.getBoardsListsByProjectId(projectId);
        List<BoardListResponse> listsResponse = listsByProjectId.stream().map(boardList -> new BoardListResponse(boardList, cardTimerService)).toList();
        return new ArrayResponse<>(listsResponse, listsResponse.size());
    }

    @PatchMapping(value = "/listsOrder/", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<ListOrderResponse> listsOrderChanged(@Valid @RequestBody ListsOrderRequest listsOrderRequest) throws NotFoundException {
        List<BoardList> boardLists = boardListService.changeListsOrder(listsOrderRequest);
        List<ListOrderResponse> listsOrderResponse = boardLists.stream().map(ListOrderResponse::new).toList();
        return new ArrayResponse<>(listsOrderResponse, listsOrderResponse.size());
    }

    @PatchMapping(value = "/name/{id}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<ListNameResponse> listNameChanged(@PathVariable Long id, @Valid @RequestBody ListNameRequest listNameRequest) throws NotFoundException {
        return new ObjectResponse<>(new ListNameResponse(boardListService.changeListName(id, listNameRequest)), 1);
    }

    @DeleteMapping(value = "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteList(@PathVariable Long id) throws NotFoundException {
        boardListService.deleteBoardList(id);
    }

}
