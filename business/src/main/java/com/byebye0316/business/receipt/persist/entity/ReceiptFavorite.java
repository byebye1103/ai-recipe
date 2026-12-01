package com.byebye0316.business.receipt.persist.entity;

import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

/**
 * 菜谱收藏表
 * @TableName receipt_favorite
 */
@Data
public class ReceiptFavorite {
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 菜谱ID
     */
    private String receiptId;

    /**
     * 收藏时间
     */
    private LocalDateTime gmtCreate;
}