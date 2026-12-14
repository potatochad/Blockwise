@file:Suppress("UNCHECKED_CAST")
package com.productivity.blockwise.Imports.Utils.VarVal

import com.lazy.kotlin.utils.log.*
import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import com.productivity.blockwise.Imports.Utils.String.*
import kotlinx.coroutines.*
import kotlin.collections.*
import com.productivity.blockwise.Imports.Utils.*
import com.lazy.kotlin.appNonUIScope


class VarInfoWorker(val varsStr: Str){
	private var dumbVars = MapVarInfo()
	var map = MapVarInfo()

	
	init {
		appNonUIScope.launch {
			dumbVars.addAll(
				//returns dumb vars
				VarsList(varsStr).vars
			)
			dumbVars.each { name, it ->
				val processed: Var<*>? = it.smart()
				if (processed == null) {
					Vlog("ExcludingVar: Error trying processVar")
				} else {
					map.add(processed)
				}
			}
		}
	}
	

	fun findVar(data: Str, varName: Str) =
	    Regex("""${Regex.escape(varName)}:([^:]+):("[^"]*"|[^,}]+)""").find(data)

		
	fun getVarValue(type: Str, raw: Str): Any? {
		val clazz = StrToClass(type) 
		if (clazz == null){
			Vlog("getVarValue ClassError: $type, $raw, $clazz")
			return null
		}
		val value = toValueOrNull(clazz, raw)
		if (value == null) Vlog("getVarValue ValueError: $type, $raw, $clazz, $value")
		return value
	}
	
}




class VarsList(
	val vars: List<Var<*>>,
) {
	constructor(map: MapVarInfo) : this(map.toList())
	constructor(varsStr: Str) : this(dumbProcess(varsStr))


	//it dumb: so values are STRING
	companion object {
		fun dumbProcess(strData: Str): List<Var<Str>>{
			var varsStr = InsideBraces(strData) ?: return emptyList()
			val result = mList<Var<Str>>()
		
			val vars = SplitTopLevel(
				varsStr,
				split = ',',
				deeper = listOf("()", "{}", "[]")
			)

			vars.forEach {
				try {
					result += Var(it)
				} catch (e: Exception) {
					Vlog("VarsList, error with var, skipping: [$it]")
				}
			}
			
			return result
		}
	}


	fun smartAll(){
		vars.filter{ it.dumb == yes }.forEach { it.smart() }
	}


	fun smart(name: Str) = vars.filter { it.name == name }.also {
		if (it.size > 1) Vlog("Duplicate var, skipping both: [$name]")
	}.singleOrNull()?.smart()
	

	override fun toString(): Str {
        val varsStr = vars.joinToString(", ") { "$it" }
        return "vars: { $varsStr }"
	}
	
}



class Var<T>(
	val name: Str,
    var value: T,
	var type: Class<*>? = value?.let { it::class.java },
	
	var changed: Bool = no,
	var marker: Int = 0,
	var dumb: Bool = no,
    var typeStr: Str = type?.name ?: "null",

	var corrupted: Bool = no,
){
	//it dumb: so values are STRING
	//PUT INTO IT   "X:Y:C" ONLYY
	constructor(varStr: Str) : this(
		name = name(varStr) ?: error("Invalid VarInfo: $varStr"),
		value = (strValue(varStr) ?: error("Invalid VarInfo: $varStr")) as T,
		type = String::class.java,
		typeStr = typeStr(varStr) ?: error("Invalid VarInfo: $varStr"),
		dumb = yes
	)

	
    companion object {
        val regex = Regex("""^([^:]+):([^:]+):(.*)$""")

        private fun name(str: Str) = regex.group(str, 1)
        private fun strValue(str: Str) = regex.group(str, 3)
        private fun typeStr(str: Str) = regex.group(str, 2)
	}
	

	fun smart(): Var<T>? {
		val clazz = StrToClass(typeStr)
	    	?: return null.also {
				Vlog("process Var ClassError: $typeStr, $value")
				corrupted = yes
			}

		val parsed = toValueOrNull(clazz, toStr(value))
	    	?: return null.also {
				Vlog("process Var ValueError: $typeStr, $value, $clazz")
				corrupted = yes
        }

		value = parsed as T
		type = clazz
		changed = yes
		dumb = no
		corrupted = no
		
		return this
	}

	
	val isNull get() = value == null
    val isChanged get() = changed
    val hasType get() = type != null

	override fun toString() = "$name:$typeStr:${ComplexTypeToStr(value)}"
	
}


class MapVarInfo {
    private val map = mutableMapOf<Str, Var<*>>()

    operator fun get(name: Str) = map[name]

    operator fun set(name: Str, info: Var<*>) {
        map[name] = info
    }

	fun <T> add(name: Str, value: T, changed: Bool = no) {
        map[name] = Var(name, value, null, changed)
	}
	fun add(info: Var<*>) {
        map[info.name] = info
	}
	

	fun <T> edit(name: Str, value: T) {
        map[name] = Var(name, value)
	}

	fun editAllChanged(edit: (Str, Var<*>) -> Var<*>) {
		map.entries
			.filter { it.value.changed }
			.forEach { (name, info) ->
				map[name] = edit(name, info)
			}
	}

	fun addAll(infos: List<Var<*>>) {
		infos.forEach { add(it) }
	}



	fun each(Do: (Str, Var<*>) -> Unit) {
		map.forEach { (name, info) ->
			Do(name, info)
		}
	}
	

    fun remove(name: Str) = map.remove(name)

    fun clear() = map.clear()

    fun contains(name: Str) = name in map

	fun toList() = map.values.toList()

	val empty: Bool
    	get() = map.isEmpty()
}



