package cz.mendelu.cenagrivet.domain.board.boardList;

import cz.mendelu.cenagrivet.domain.board.boardList.requests.ListNameRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.requests.ListOrderRequest;
import cz.mendelu.cenagrivet.domain.board.boardList.requests.ListsOrderRequest;
import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.enums.BoardTemplate;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BoardListService {
    private final BoardListRepository boardListRepository;

    public BoardListService(BoardListRepository boardListRepository) {
        this.boardListRepository = boardListRepository;
    }

    public Optional<BoardList> createBoardList(BoardList boardList) {
        return Optional.of(boardListRepository.save(boardList));
    }

    public List<BoardList> getBoardsListsByProjectId(Long projectId) {
        return boardListRepository.findByProject_IdOrderByListOrderAsc(projectId);
    }

    public Optional<BoardList> getBoardListById(Long boardListId) {
        return boardListRepository.findById(boardListId);
    }

    public void createBoard(BoardTemplate boardTemplate, Long projectId, ProjectService projectService) {
        if (boardTemplate == BoardTemplate.KANBAN){
            Project project = projectService.getProjectById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
            List<String> names = List.of("Úkoly","Probíhající","Testing","Hotovo");
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i);
                BoardList boardList = new BoardList();
                boardList.setName(name);
                boardList.setListOrder(i);
                boardList.setProject(project);
                createBoardList(boardList);
            }
        }
    }

    public List<BoardList> changeListsOrder(ListsOrderRequest listsOrderRequest) {
        List<BoardList> boardLists = new ArrayList<>();
        for (ListOrderRequest listOrderRequest : listsOrderRequest.getListOrderRequests()){
            BoardList boardList = getBoardListById(listOrderRequest.getBoardListId()).orElseThrow(() -> new NotFoundException("Board not found"));
            boardList.setListOrder(listOrderRequest.getNewOrder());
            boardLists.add(boardListRepository.save(boardList));
        }
        return boardLists;
    }

    public BoardList changeListName(Long boardListId, ListNameRequest listNameRequest) {
        BoardList boardList = getBoardListById(boardListId).orElseThrow(() -> new NotFoundException("Board list not found"));
        boardList.setName(listNameRequest.getName());
        return boardListRepository.save(boardList);
    }

    public void deleteBoardList(Long boardListId) {
        boardListRepository.deleteById(boardListId);
    }
}
