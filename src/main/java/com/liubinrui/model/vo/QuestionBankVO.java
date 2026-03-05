package com.liubinrui.model.vo;

import cn.hutool.json.JSONUtil;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liubinrui.model.entity.Question;
import com.liubinrui.model.entity.QuestionBank;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 题库视图
 *
 * @author <a href="https://github.com/liyupi">程序员鱼皮</a>
 * @from <a href="https://www.code-nav.cn">编程导航学习圈</a>
 */
@Data
public class QuestionBankVO implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 描述
     */
    private String description;

    /**
     * 图片
     */
    private String picture;

    /**
     * 创建用户 id
     */
    private Long userId;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;


    /**
     * 创建用户信息
     */
    private UserVO user;
    /**
     * 题库里的题目列表
     */
    Page<Question> questionPage;
    /**
     * 封装类转对象
     *
     * @param QuestionBankVO
     * @return
     */
    public static QuestionBank voToObj(QuestionBankVO QuestionBankVO) {
        if (QuestionBankVO == null) {
            return null;
        }
        QuestionBank QuestionBank = new QuestionBank();
        BeanUtils.copyProperties(QuestionBankVO, QuestionBank);

        return QuestionBank;
    }

    /**
     * 对象转封装类
     *
     * @param QuestionBank
     * @return
     */
    public static QuestionBankVO objToVo(QuestionBank QuestionBank) {
        if (QuestionBank == null) {
            return null;
        }
        QuestionBankVO QuestionBankVO = new QuestionBankVO();
        BeanUtils.copyProperties(QuestionBank, QuestionBankVO);
        return QuestionBankVO;
    }
}
