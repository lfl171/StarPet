# StarPet ProGuard 规则
# 当前 release 未开启混淆（isMinifyEnabled = false），本文件为后续开启预留。
# 若开启混淆，请保留 Room/Compose/悬浮服务相关类：
#-keep class com.starpet.core.database.** { *; }
#-keep class com.starpet.service.floatingpet.** { *; }
#-keep class com.starpet.core.model.** { *; }
