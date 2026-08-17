"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { CartResponse, emptyCart } from "@/lib/cart";

type CartContextValue = {
  cart: CartResponse;
  loading: boolean;
  refreshing: boolean;
  addItem: (variantId: number, quantity?: number) => Promise<CartResponse>;
  updateItem: (itemId: number, quantity: number) => Promise<CartResponse>;
  removeItem: (itemId: number) => Promise<void>;
  clearCart: () => Promise<void>;
  refreshCart: () => Promise<CartResponse | null>;
};

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({ children }: { children: React.ReactNode }) {
  const { user, loading: authLoading, authFetch } = useAuth();
  const [cart, setCart] = useState<CartResponse>(emptyCart);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const buyerEnabled = Boolean(user?.roles.includes("BUYER"));

  const refreshCart = useCallback(async () => {
    if (!buyerEnabled) {
      setCart(emptyCart);
      setLoading(false);
      return null;
    }
    setRefreshing(true);
    try {
      const response = await authFetch<CartResponse>("/buyer/cart");
      setCart(response);
      return response;
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [authFetch, buyerEnabled]);

  useEffect(() => {
    if (authLoading) return;
    void Promise.resolve().then(refreshCart);
  }, [authLoading, refreshCart]);

  const addItem = useCallback(async (variantId: number, quantity = 1) => {
    const response = await authFetch<CartResponse>("/buyer/cart/items", {
      method: "POST",
      body: JSON.stringify({ variantId, quantity }),
    });
    setCart(response);
    return response;
  }, [authFetch]);

  const updateItem = useCallback(async (itemId: number, quantity: number) => {
    const response = await authFetch<CartResponse>(`/buyer/cart/items/${itemId}`, {
      method: "PATCH",
      body: JSON.stringify({ quantity }),
    });
    setCart(response);
    return response;
  }, [authFetch]);

  const removeItem = useCallback(async (itemId: number) => {
    await authFetch(`/buyer/cart/items/${itemId}`, { method: "DELETE" });
    await refreshCart();
  }, [authFetch, refreshCart]);

  const clearCart = useCallback(async () => {
    await authFetch("/buyer/cart/items", { method: "DELETE" });
    setCart(emptyCart);
  }, [authFetch]);

  const value = useMemo<CartContextValue>(() => ({
    cart,
    loading: authLoading || loading,
    refreshing,
    addItem,
    updateItem,
    removeItem,
    clearCart,
    refreshCart,
  }), [addItem, authLoading, cart, clearCart, loading, refreshCart, refreshing, removeItem, updateItem]);

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const context = useContext(CartContext);
  if (!context) throw new Error("useCart must be used inside CartProvider.");
  return context;
}
