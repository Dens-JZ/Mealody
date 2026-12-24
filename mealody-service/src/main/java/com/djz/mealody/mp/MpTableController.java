package com.djz.mealody.mp;

import com.djz.mealody.common.Result;
import com.djz.mealody.mp.dto.TableSaveReq;
import com.djz.mealody.mp.dto.TableVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 小程序今日桌接口（09 §6.2）：GET/PUT /api/mp/tables、DELETE /api/mp/tables/{id} */
@RestController
@RequestMapping("/api/mp/tables")
@RequiredArgsConstructor
public class MpTableController {

    private final MpTableService tableService;

    /** 默认：今天的草稿/已确认桌 + 近 30 天已确认历史；传 from/to（yyyy-MM-dd）按日期范围取已确认桌 */
    @GetMapping
    public Result<List<TableVO>> list(HttpServletRequest req,
                                      @RequestParam(required = false) String from,
                                      @RequestParam(required = false) String to) {
        return Result.ok(tableService.list(mpUserId(req), from, to));
    }

    @PutMapping
    public Result<TableVO> save(HttpServletRequest req, @RequestBody TableSaveReq body) {
        return Result.ok(tableService.save(mpUserId(req), body));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(HttpServletRequest req, @PathVariable Long id) {
        tableService.delete(mpUserId(req), id);
        return Result.ok(null);
    }

    private Long mpUserId(HttpServletRequest req) {
        return (Long) req.getAttribute("mpUserId");
    }
}
