package com.naury.kinetica.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * 고른 순서를 지키는 사진 선택 상태. [KMediaGridCell]의 순서 번호와 [KMediaGrid]의 끌어 고르기에 그대로 쓸 수 있다.
 * 키는 사진 id처럼 항목마다 다르고 바뀌지 않는 값이어야 한다.
 *
 * [rememberKMediaSelectionState]는 키가 Bundle에 넣을 수 있는 값(문자열, 숫자, Parcelable 등)이면 회전이나 접고 펴기 뒤에도
 * 고른 순서를 지킨다. 그렇지 않은 키라면 이 클래스를 ViewModel 같은 곳에 직접 만들어 둔다.
 *
 * @param limit 고를 수 있는 최대 수. 1보다 작으면 [IllegalArgumentException]을 던진다.
 * @param initial 처음 고른 키. 순서대로 번호가 붙고, 겹친 키는 한 번만, [limit]을 넘는 키는 버린다.
 */
@Stable
public class KMediaSelectionState<K : Any>(public val limit: Int = Int.MAX_VALUE, initial: List<K> = emptyList()) {
    init {
        require(limit >= 1) { "limit은 1 이상이어야 합니다." }
    }

    private val chosen = mutableStateListOf<K>().apply { addAll(initial.distinct().take(limit)) }

    /** 고른 키. 고른 순서대로다. */
    public val keys: List<K> get() = chosen

    /** 고른 수 */
    public val count: Int get() = chosen.size

    /** 더 고를 수 있는 수. 0 이상이다. [KMediaGrid]의 selectionCapacity에 그대로 넘긴다. */
    public val remaining: Int get() = (limit - chosen.size).coerceAtLeast(0)

    /** [limit]만큼 골라 더 고를 수 없다. */
    public val isFull: Boolean get() = chosen.size >= limit

    /** [key]를 골랐는지 */
    public fun isSelected(key: K): Boolean = key in chosen

    /** [key]를 고른 순서(1부터). 고르지 않았으면 null이다. */
    public fun orderOf(key: K): Int? = chosen.indexOf(key).takeIf { it >= 0 }?.plus(1)

    /**
     * [key]를 고르거나 푼다. 다 채운 상태에서 새로 고르려 하면 바꾸지 않고 false를 돌려준다.
     * 푼 키 뒤의 번호는 하나씩 당겨진다.
     *
     * @return 요청한 상태가 되었으면 true. 이미 그 상태였어도 true다.
     */
    public fun setSelected(key: K, selected: Boolean): Boolean = when {
        !selected -> {
            chosen.remove(key)
            true
        }

        key in chosen -> true

        isFull -> false

        else -> chosen.add(key)
    }

    /**
     * [key]의 선택을 뒤집는다.
     *
     * @return 바뀌었으면 true. 다 채워서 고르지 못했으면 false다.
     */
    public fun toggle(key: K): Boolean = setSelected(key, !isSelected(key))

    /** 모두 푼다. */
    public fun clear() {
        chosen.clear()
    }
}

/**
 * 구성 안에 [KMediaSelectionState]를 기억한다. [limit]이 바뀌면 새 상태를 만든다.
 * 키를 모두 저장할 수 있으면 화면이 다시 만들어져도 고른 순서를 되살리고, 하나라도 저장할 수 없으면 저장하지 않는다.
 *
 * @param limit 고를 수 있는 최대 수. 1보다 작으면 [IllegalArgumentException]을 던진다.
 */
@Composable
public fun <K : Any> rememberKMediaSelectionState(limit: Int = Int.MAX_VALUE): KMediaSelectionState<K> =
    rememberSaveable(limit, saver = selectionSaver(limit)) { KMediaSelectionState(limit) }

private fun <K : Any> selectionSaver(limit: Int): Saver<KMediaSelectionState<K>, Any> = Saver(
    save = { state -> state.keys.toList().takeIf { keys -> keys.all { canBeSaved(it) } }?.let { ArrayList<Any>(it) } },
    restore = { saved ->
        @Suppress("UNCHECKED_CAST")
        KMediaSelectionState(limit, saved as List<K>)
    },
)
