package com.productivity.blockwise.Imports.Utils

import com.productivity.blockwise.Imports.Utils.Log.*
import com.productivity.blockwise.Imports.Utils.AppsAndDevice.*
import com.productivity.blockwise.Imports.Utils.ToX.*
import com.productivity.blockwise.Imports.Utils.VarVal.*
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.collections.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import org.mozilla.javascript.Context
import com.lazy.kotlin.scope
import com.lazy.kotlin.appScope



class LazyBatch(
    val update: Do,
    val delay: Long = 50
) {
	private val actions = linkedSetOf<Do>()
	private var depth = 0
    private var job: Job? = null

    operator fun invoke(block: Do) {
		MainThreadOnly()
        depth++
        try { block() }
        finally {
            if (--depth == 0) flush()
        }
    }

    operator fun <T> invoke(value: T, Do: Do? = null) =
        By(value).onSet { _, id, _ ->
			MainThreadOnly()
			actions += Do ?: update
            if (depth == 0) schedule()
        }

    private fun schedule() {
		MainThreadOnly()
        job?.cancel()
        job = appScope.launch {
            delay(delay)
            flush()
        }
    }

    private fun flush() {
		MainThreadOnly()
        job?.cancel()
		val pending = actions.toList()
        actions.clear()
        pending.forEach { it() }
    }
}


operator fun CoroutineScope.invoke(
    block: suspend CoroutineScope.() -> Unit
) = launch(block = block)



fun RunJs(script: Str): Any? {
    val ctx = Context.enter()
    ctx.optimizationLevel = -1
    val scope = ctx.initStandardObjects()
    return ctx.evaluateString(scope, script, "<cmd>", 1, null)
}



@Composable
fun OnceEach(
    s: Any = 1000,
    condition: () -> Bool = { yes },
    action: Wait
) {
	RunOnce {
		while (condition()) {
			action()
			delay(toL(s))
		}
	}
}
fun Each(
	s: Any = 1000,
    condition: () -> Bool = { yes },
    action: Do
) {
	Do {
		while (condition()) {
			action()
			delay(toL(s))
		}
	}
}


@Composable
fun RunOnce(
    key1: Any? = Unit,
    key2: Any? = Unit,
    Do: suspend DisposableEffectScope.() -> Unit
) {
    val scope = rememberCoroutineScope()

    DisposableEffect(key1, key2) {
        scope.launch {
            Do(this@DisposableEffect)
        }

        onDispose {
            scope.launch {
                Do(this@DisposableEffect)
            }
        }
    }
}

fun wait(x: Any = 20, Do: Wait) {
    appScope.launch {
		try {
			wait(x)
			Do()
		} catch (e: Exception) {
			log("<fun wait>: ${e.message}")
		}
    }
}
suspend fun wait(x: Any = 20) { delay(toL(x)) }


fun Do(eLog: Str="", onError: Wait ={}, Do: Wait) {
	var whereCalled by mState("")
	appScope.launch {
		try {
			whereCalled = callerId(2)
			Do()
		} catch (e: CancellationException) {
			throw e
		} catch (e: Exception) {
			Vlog("Do error, $eLog: ${e.message}, $whereCalled")
			onError()
		}
	} 
}
fun NoLag(onError: Str = "noLag error", Do: Wait) {
    appScope.launch(Dispatchers.Default) {
		try {
			Do()
		} catch (e: Exception) {
			Vlog("$onError: ${e.message}")
		}
    }
}


inline fun check(
    condition: Bool,
    msg: Str = "",
    Do: Do = {},
) {
	if (condition) {
		if (msg.isNotEmpty()) Vlog(msg)
		Do()        // safe
	}
}


fun <T> runHeavyTask(
    task: () -> T,         
    onResult: Do_<T>  
) {
    CoroutineScope(Dispatchers.Default).launch { // off UI
        val result = task()                       // run heavy work
        withContext(Dispatchers.Main) {           // back to UI
            onResult(result)                      // update Compose with result
        }
    }
}








