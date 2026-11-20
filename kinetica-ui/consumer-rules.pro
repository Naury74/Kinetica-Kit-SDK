# Material 3 없이 kinetica-ui를 쓰는 앱에서 R8이 KineticaMaterial의 Material 3 참조를 누락 클래스로 막지 않게 한다.
# 그 함수(KineticaColors.from, SurfaceStyles.material)는 Material 3가 있는 앱만 부른다.
-dontwarn androidx.compose.material3.ColorScheme
