package com.ba.escuchador.mdb.util;

public class TimeCounter {


	/**
	 * en millisegundos el momento en que se ejecuto metodo 'next()' por ultima vez
	 */
	private long mMilliseconds = 0;

	/**
	 * para un millisegundo en particular el contador de cuantas veces se invoco el
	 * metodo 'next()'
	 */
	private int mCount = 0;

	/**
	 * metodo thread-safe permite hacer calculos para llevar cantidad de veces
	 * dentro del presente tiempo (en milliseconds) se invoco este metodo
	 */
	public synchronized void next() {
		if (mMilliseconds != System.currentTimeMillis()) {
			mCount = 0;
			mMilliseconds = System.currentTimeMillis();
		}
		mCount++;
	}

	/**
	 * similar que java.lang.System.currentTimeMillis
	 * 
	 * @return
	 */
	public long getMilliseconds() {
		return mMilliseconds;
	}

	/**
	 * cuantos dentro del milliseconds han sido pedidos en la practica cuantas veces
	 * dentro del presente millisecond se ha llamado el metodo 'next()'
	 * 
	 * @return
	 */
	public int getCount() {
		return mCount;
	}


}
