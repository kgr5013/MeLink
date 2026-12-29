package backend.spring.melinkbackend.ai.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiMealMapper {
    int copyKnownMenus();
    List<String> findPendingMenuNames(@Param("limit") int limit);
    int saveMenu(@Param("menuNameKo") String menuNameKo,
                 @Param("menuNameVi") String menuNameVi,
                 @Param("ingredientDescriptionKo") String ingredientDescriptionKo,
                 @Param("ingredientDescriptionVi") String ingredientDescriptionVi);
}
