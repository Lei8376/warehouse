package com.warehouse.module.adminops.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WarehouseWorkflowMapper {
    @Select("SELECT pack_photo_required FROM warehouse_workflow_settings WHERE id=1")
    boolean packPhotoRequired();


    @Update("UPDATE warehouse_workflow_settings SET pack_photo_required=#{pack} WHERE id=1")
    void photos(@Param("pack") boolean pack);

    @Select("SELECT photo_shortcut FROM warehouse_workflow_settings WHERE id=1")
    String photoShortcut();

    @Update("UPDATE warehouse_workflow_settings SET photo_shortcut=#{key} WHERE id=1")
    void setPhotoShortcut(@Param("key") String key);

    @Select("SELECT package_sign_enabled FROM warehouse_workflow_settings WHERE id = 1")
    boolean isPackageSignEnabled();

    @Select("SELECT package_sign_enabled FROM warehouse_workflow_settings WHERE id = 1 FOR SHARE")
    boolean lockPackageSignEnabled();

    @Update("UPDATE warehouse_workflow_settings SET package_sign_enabled = #{enabled} WHERE id = 1")
    void setPackageSignEnabled(@Param("enabled") boolean enabled);
}
